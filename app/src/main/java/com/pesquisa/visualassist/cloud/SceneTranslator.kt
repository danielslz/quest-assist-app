package com.pesquisa.visualassist.cloud

import android.util.Log
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Traduz a descrição de cena de inglês para português (offline após o download,
 * ML Kit). O modelo VLM leve (SmolVLM) tende a responder em inglês; traduzimos
 * antes de falar.
 *
 * Só deve existir quando a nuvem estiver ativa (opt-in): o modelo (~30 MB) é
 * baixado na primeira vez e esse download exige rede. Criar esta classe não
 * baixa nada; o download começa em [prepare] ou no primeiro [toPortuguese].
 * Assim, com a nuvem desligada, o app não faz nenhum acesso à rede (Req. 7.4).
 */
class SceneTranslator {

  private val translator = Translation.getClient(
    TranslatorOptions.Builder()
      .setSourceLanguage(TranslateLanguage.ENGLISH)
      .setTargetLanguage(TranslateLanguage.PORTUGUESE)
      .build()
  )

  private val preparing = AtomicBoolean(false)

  /**
   * Baixa o modelo EN->PT antecipadamente (só na 1a vez; requer rede nesse
   * momento), para a primeira descrição não esperar. Idempotente: chamadas
   * repetidas não disparam novos downloads, exceto após uma falha.
   */
  fun prepare() {
    if (!preparing.compareAndSet(false, true)) return
    translator.downloadModelIfNeeded(DownloadConditions.Builder().build())
      .addOnSuccessListener { Log.i(TAG, "modelo de tradução pronto") }
      .addOnFailureListener {
        preparing.set(false) // permite nova tentativa depois
        Log.w(TAG, "falha ao baixar modelo de tradução: ${it.message}")
      }
  }

  /**
   * Traduz [text] para pt. Garante o modelo antes de traduzir; se o modelo não
   * estiver disponível (ex.: sem internet na 1a vez) ou a tradução falhar, chama
   * [onResult] com o texto original (fallback): melhor em inglês que nada.
   */
  fun toPortuguese(text: String, onResult: (String) -> Unit) {
    translator.downloadModelIfNeeded(DownloadConditions.Builder().build())
      .addOnSuccessListener {
        translator.translate(text)
          .addOnSuccessListener { onResult(it) }
          .addOnFailureListener {
            Log.w(TAG, "falha na tradução: ${it.message}")
            onResult(text)
          }
      }
      .addOnFailureListener {
        Log.w(TAG, "modelo de tradução indisponível: ${it.message}")
        onResult(text)
      }
  }

  fun close() = runCatching { translator.close() }

  companion object {
    private const val TAG = "VisualAssistTranslate"
  }
}
