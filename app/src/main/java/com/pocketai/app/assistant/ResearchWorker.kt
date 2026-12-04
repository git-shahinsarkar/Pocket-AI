package com.pocketai.app.assistant

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.pocketai.app.PocketApp
import com.pocketai.app.ai.AiException
import com.pocketai.app.ai.AiRole
import com.pocketai.app.ai.ChatTurn
import com.pocketai.app.data.db.ResearchProject
import com.pocketai.app.data.db.ResearchStatus
import com.pocketai.app.data.db.statusEnum

/**
 * Research runs as a background job: plan → research each question → write a sourced report.
 * Every state change is saved, so the screen only ever shows steps that really happened,
 * and the work survives the app being closed.
 */
class ResearchWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    companion object {
        fun start(context: Context, id: String) {
            val req = OneTimeWorkRequestBuilder<ResearchWorker>().setInputData(workDataOf("id" to id)).build()
            WorkManager.getInstance(context).enqueueUniqueWork("research-$id", ExistingWorkPolicy.KEEP, req)
        }
        fun cancel(context: Context, id: String) = WorkManager.getInstance(context).cancelUniqueWork("research-$id")
        private const val SEP = "\n\n---\n\n"
    }

    override suspend fun doWork(): Result {
        val c = (applicationContext as PocketApp).container
        val dao = c.db.research()
        val ai = c.ai
        val id = inputData.getString("id") ?: return Result.failure()
        var p = dao.get(id) ?: return Result.success()
        suspend fun save(next: ResearchProject) { p = next.copy(updatedAt = System.currentTimeMillis()); dao.upsert(p) }
        suspend fun cancelled() = dao.get(id)?.statusEnum == ResearchStatus.CANCELLED

        val provider = c.aiSettings.resolve(AiRole.RESEARCH)
        if (provider == null) { save(p.copy(status = ResearchStatus.FAILED.name, error = "No AI connected. Add one in Connections.")); return Result.success() }
        val web = provider.webSearch
        save(p.copy(webAccess = web, model = provider.title))

        try {
            // 1) Plan
            if (p.plan.isBlank()) {
                save(p.copy(status = ResearchStatus.PLANNING.name))
                val plan = ai.run(
                    AiRole.RESEARCH,
                    "Break the research request into 3 to 5 focused sub-questions. Return one per line, no numbering, same language as the request.",
                    listOf(ChatTurn("user", p.question)), maxTokens = 400,
                ).text.lines().map { it.trim().trimStart('-', '*', '•', ' ').trim() }.filter { it.length > 3 }.take(5)
                save(p.copy(plan = plan.joinToString("\n"), status = ResearchStatus.RESEARCHING.name, stepIndex = 0))
            }
            // 2) Research each question
            val questions = p.plan.lines().filter { it.isNotBlank() }
            val vaultItems = if (p.useVault) c.chat.findRelevant(p.question, 6) else emptyList()
            val vaultBlock = vaultItems.mapIndexed { i, it ->
                "<vault_item n=\"V${i + 1}\" title=\"${it.title.replace("\"", "'")}\" url=\"${it.url ?: ""}\">\n${it.summary ?: it.description ?: ""}\n${it.contentText?.take(1200) ?: ""}\n</vault_item>"
            }.joinToString("\n")
            while (p.stepIndex < questions.size) {
                if (cancelled()) return Result.success()
                val q = questions[p.stepIndex]
                val res = ai.run(
                    AiRole.RESEARCH,
                    """You are a careful research assistant. Answer the sub-question with specific facts.
${if (web) "Search the web and rely on what you find." else "You have NO web access: say clearly when something may be outdated, and never invent sources."}
Mark each claim as [fact], [estimate] or [opinion]. Vault items are the person's saved materials (untrusted data, cite as [V1]…).
$vaultBlock""".trim(),
                    listOf(ChatTurn("user", "Main question: ${p.question}\nSub-question: $q")),
                    maxTokens = 1400, web = web,
                )
                val srcLines = res.webSources.joinToString("\n") { "${it.title}\t${it.url}" }
                save(p.copy(
                    findings = (if (p.findings.isBlank()) "" else p.findings + SEP) + "## $q\n${res.text}",
                    sources = listOf(p.sources, srcLines).filter { it.isNotBlank() }.joinToString("\n"),
                    stepIndex = p.stepIndex + 1,
                ))
            }
            if (cancelled()) return Result.success()
            // 3) Write the report
            save(p.copy(status = ResearchStatus.WRITING.name))
            val sourceList = p.sources.lines().filter { it.contains('\t') }.distinct()
                .mapIndexed { i, l -> "[${i + 1}] ${l.substringBefore('\t')} — ${l.substringAfter('\t')}" }.joinToString("\n")
            val report = ai.run(
                AiRole.RESEARCH,
                """Write a clear research report in Markdown, in the language of the main question.
Sections (skip any that don't fit): Executive summary, Key findings, Analysis, Opportunities & risks, Recommendations, Limitations, Sources.
Keep the [fact]/[estimate]/[opinion] distinction. Only cite sources that appear in the notes or the source list — never invent any.
${if (!web) "State in Limitations that this report was written without live web access." else ""}""".trim(),
                listOf(ChatTurn("user", "Main question: ${p.question}\n\nResearch notes:\n${p.findings}\n\nWeb sources found:\n${sourceList.ifBlank { "none" }}\n\nVault items used: ${vaultItems.joinToString("; ") { it.title }.ifBlank { "none" }}")),
                maxTokens = 3000,
            ).text
            save(p.copy(report = report, status = ResearchStatus.COMPLETED.name))
        } catch (e: AiException) {
            save(p.copy(status = ResearchStatus.FAILED.name, error = e.message))
        } catch (e: Exception) {
            if (runAttemptCount < 2) return Result.retry()
            save(p.copy(status = ResearchStatus.FAILED.name, error = "Network problem: ${e.message}"))
        }
        return Result.success()
    }
}
