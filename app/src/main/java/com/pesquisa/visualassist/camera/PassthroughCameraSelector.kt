package com.pesquisa.visualassist.camera

/**
 * Escolhe quais câmeras do sistema são as de passthrough (esquerda/direita), a
 * partir dos vendor tags da Meta. Lógica pura, testável em JVM.
 *
 * Regras (documentação da Passthrough Camera API):
 *  - `com.meta.extra_metadata.camera_source` vale SEMPRE 0 nas câmeras RGB de
 *    passthrough; outras câmeras (avatar = 1, outras = 3...) são ignoradas.
 *  - `com.meta.extra_metadata.position`: 0 = esquerda, 1 = direita.
 *  - Se mais de uma câmera disputar o mesmo olho, vale a primeira.
 *
 * Bug que isto corrige (Horizon OS v210, Quest 3): o sistema passou a expor as
 * câmeras 60 e 70 com `camera_source=3` e `position=0`. Como o código antigo só
 * olhava a posição, o olho esquerdo era sobrescrito pela câmera 70, que não é de
 * passthrough, e a câmera não abria.
 *
 * Compatibilidade: se nenhuma câmera tiver `camera_source` legível (tag ausente),
 * cai no comportamento antigo (só posição), sem sobrescrever.
 */
object PassthroughCameraSelector {

  /** Câmera do sistema com os vendor tags lidos (null = tag ausente/ilegível). */
  data class Candidate(val id: String, val source: Int?, val position: Int?)

  const val SOURCE_PASSTHROUGH_RGB = 0

  fun select(cameras: List<Candidate>): Map<CameraEye, String> {
    val anySourceKnown = cameras.any { it.source != null }
    val eligible = if (anySourceKnown) {
      cameras.filter { it.source == SOURCE_PASSTHROUGH_RGB }
    } else {
      cameras
    }
    val out = LinkedHashMap<CameraEye, String>()
    for (c in eligible) {
      val eye = when (c.position) {
        0 -> CameraEye.LEFT
        1 -> CameraEye.RIGHT
        else -> continue
      }
      out.putIfAbsent(eye, c.id) // a primeira vence; não sobrescreve
    }
    return out
  }
}
