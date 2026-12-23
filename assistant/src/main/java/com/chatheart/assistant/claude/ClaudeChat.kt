package com.chatheart.assistant.claude

import com.anthropic.client.AnthropicClient
import com.anthropic.client.okhttp.AnthropicOkHttpClient
import com.anthropic.errors.AnthropicIoException
import com.anthropic.errors.AnthropicServiceException
import com.anthropic.errors.PaymentRequiredException
import com.anthropic.errors.PermissionDeniedException
import com.anthropic.errors.RateLimitException
import com.anthropic.errors.UnauthorizedException
import com.anthropic.models.beta.AnthropicBeta
import com.anthropic.models.beta.messages.BetaBase64ImageSource
import com.anthropic.models.beta.messages.BetaContentBlockParam
import com.anthropic.models.beta.messages.BetaImageBlockParam
import com.anthropic.models.beta.messages.BetaMessage
import com.anthropic.models.beta.messages.BetaMessageParam
import com.anthropic.models.beta.messages.BetaOutputConfig
import com.anthropic.models.beta.messages.BetaStopReason
import com.anthropic.models.beta.messages.BetaTextBlockParam
import com.anthropic.models.beta.messages.MessageCreateParams
import java.time.Duration

class ClaudeError(message: String) : Exception(message)

/**
 * One conversation with Claude. Pure Kotlin (no Android imports) so it compiles on a plain JVM.
 *
 * The history is append-only: Claude's replies are sent back exactly as received
 * (thinking blocks included), which the current models require.
 */
class ClaudeChat(apiKey: String, private val model: String) {

    private val client: AnthropicClient = AnthropicOkHttpClient.builder()
        .apiKey(apiKey)
        .timeout(Duration.ofSeconds(90))
        .build()

    private sealed interface Entry {
        class User(val param: BetaMessageParam) : Entry
        class Assistant(val message: BetaMessage) : Entry
    }

    private val history = mutableListOf<Entry>()
    private var generation = 0

    /** Forgets the conversation. A reply still in flight for the old conversation is dropped. */
    fun reset() = synchronized(history) {
        history.clear()
        generation++
    }

    fun close() = client.close()

    /**
     * Sends a question (and optionally a JPEG screenshot, base64) and returns the reply text.
     * Blocking: call off the main thread.
     */
    fun ask(question: String, screenshotJpegBase64: String?): String {
        val blocks = mutableListOf<BetaContentBlockParam>()
        if (screenshotJpegBase64 != null) {
            blocks += BetaContentBlockParam.ofImage(
                BetaImageBlockParam.builder()
                    .source(
                        BetaBase64ImageSource.builder()
                            .mediaType(BetaBase64ImageSource.MediaType.IMAGE_JPEG)
                            .data(screenshotJpegBase64)
                            .build(),
                    )
                    .build(),
            )
        }
        val text = question.trim().ifEmpty {
            if (screenshotJpegBase64 != null) DEFAULT_QUESTION else "ช่วยต่อจากเดิมหน่อย"
        }
        blocks += BetaContentBlockParam.ofText(BetaTextBlockParam.builder().text(text).build())
        val userEntry = Entry.User(BetaMessageParam.ofUserOfContentBlockParams(blocks))

        // Only hold the lock to read/append, never during the network call.
        val (snapshot, gen) = synchronized(history) { (history + userEntry) to generation }

        val response = send(snapshot)
        if (response.stopReason().orElse(null) == BetaStopReason.REFUSAL) {
            throw ClaudeError("Claude ปฏิเสธที่จะตอบคำถามนี้")
        }
        val reply = response.content()
            .mapNotNull { it.text().orElse(null)?.text() }
            .joinToString("\n")
            .trim()
        if (reply.isEmpty()) throw ClaudeError("Claude ไม่ได้ตอบข้อความกลับมา ลองถามใหม่")
        synchronized(history) {
            // Append-only, and only if nobody reset or advanced the chat meanwhile.
            if (generation == gen && history.size == snapshot.size - 1) {
                history += userEntry
                history += Entry.Assistant(response)
            }
        }
        return reply
    }

    private fun send(messages: List<Entry>): BetaMessage {
        val builder = MessageCreateParams.builder()
            .model(model)
            .maxTokens(4000L)
            .system(SYSTEM_PROMPT)
            // Quick answers: the user is waiting on top of another app.
            .outputConfig(BetaOutputConfig.builder().effort(BetaOutputConfig.Effort.LOW).build())

        // Server-side refusal fallback exists for Opus / Sonnet, not for Haiku.
        if (!model.startsWith("claude-haiku")) {
            builder.addBeta(AnthropicBeta.SERVER_SIDE_FALLBACK_2026_07_01).fallbacksDefault()
        }
        for (entry in messages) {
            when (entry) {
                is Entry.User -> builder.addMessage(entry.param)
                is Entry.Assistant -> builder.addMessage(entry.message)
            }
        }

        return try {
            client.beta().messages().create(builder.build())
        } catch (e: UnauthorizedException) {
            throw ClaudeError("API key ไม่ถูกต้อง ตรวจดูในหน้าตั้งค่า")
        } catch (e: PermissionDeniedException) {
            throw ClaudeError("key นี้ใช้รุ่น $model ไม่ได้")
        } catch (e: PaymentRequiredException) {
            throw ClaudeError("เครดิตหมด เติมเงินที่ platform.claude.com")
        } catch (e: RateLimitException) {
            throw ClaudeError("ใช้ถี่เกินไป หรือถึงวงเงินที่ตั้งไว้ รอสักครู่แล้วลองใหม่")
        } catch (e: AnthropicServiceException) {
            throw ClaudeError("Claude ตอบกลับผิดพลาด (${e.statusCode()}): ${e.message}")
        } catch (e: AnthropicIoException) {
            throw ClaudeError("เชื่อมต่อไม่ได้ ตรวจอินเทอร์เน็ต")
        }
    }

    companion object {
        val MODELS = listOf(
            "claude-opus-5-6" to "Opus 5.6 (ฉลาดสุด ~0.5–1 บาท/ครั้ง)",
            "claude-sonnet-5-6" to "Sonnet 5.6 (กลาง ๆ ~0.25–0.5 บาท/ครั้ง)",
            "claude-haiku-5-5" to "Haiku 5.5 (เร็ว ถูกมาก ~0.02 บาท/ครั้ง)",
        )

        const val DEFAULT_QUESTION =
            "ดูหน้าจอนี้แล้วช่วยหน่อย: บอกสั้น ๆ ว่าตอนนี้อยู่หน้าอะไร และสิ่งที่น่าจะเป็นประโยชน์ที่สุดกับฉันตอนนี้คืออะไร"

        private const val SYSTEM_PROMPT = """คุณคือผู้ช่วยที่ลอยอยู่บนหน้าจอมือถือ Android ของผู้ใช้ ผู้ใช้กำลังใช้แอปอื่นอยู่ และกดเรียกคุณให้ดูภาพหน้าจอขณะนั้น
- ตอบเป็นภาษาไทย สั้น กระชับ อ่านจบได้ในแท็บเล็ก ๆ (ประมาณไม่เกิน 6 บรรทัด เว้นแต่ผู้ใช้ขอรายละเอียด)
- ตอบจากสิ่งที่เห็นในภาพจริง ถ้าอ่านไม่ชัดหรือไม่แน่ใจ ให้บอกตรง ๆ อย่าเดา
- ถ้าเป็นเกม ให้คำแนะนำได้ แต่บอกด้วยว่าข้อมูลเมตาหรือแพตช์ของคุณอาจไม่อัปเดต
- เรื่องยา สุขภาพ เงิน หรือกฎหมาย ให้ข้อมูลทั่วไปและแนะนำให้ถามผู้เชี่ยวชาญ
- ห้ามใช้ markdown หนัก ๆ (ไม่มีตาราง ไม่มีหัวข้อ #, ไม่มี **) ใช้ขีด - ได้"""
    }
}
