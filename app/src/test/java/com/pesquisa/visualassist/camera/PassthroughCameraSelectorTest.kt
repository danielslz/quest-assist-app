package com.pesquisa.visualassist.camera

import com.pesquisa.visualassist.camera.PassthroughCameraSelector.Candidate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PassthroughCameraSelectorTest {

  @Test fun horizonV210_ignoraCameras60e70() {
    // Valores reais lidos via `dumpsys media.camera` no Quest 3 (Horizon OS v210).
    val cams = listOf(
      Candidate("1", source = 1, position = null), // avatar
      Candidate("50", source = 0, position = 0),
      Candidate("51", source = 0, position = 1),
      Candidate("60", source = 3, position = 0),
      Candidate("70", source = 3, position = 0),
    )
    assertEquals(
      mapOf(CameraEye.LEFT to "50", CameraEye.RIGHT to "51"),
      PassthroughCameraSelector.select(cams),
    )
  }

  @Test fun horizonV207_soPassthrough() {
    val cams = listOf(
      Candidate("1", source = 1, position = null),
      Candidate("50", source = 0, position = 0),
      Candidate("51", source = 0, position = 1),
    )
    assertEquals(
      mapOf(CameraEye.LEFT to "50", CameraEye.RIGHT to "51"),
      PassthroughCameraSelector.select(cams),
    )
  }

  @Test fun primeiraCameraDoOlhoVence() {
    val cams = listOf(
      Candidate("50", source = 0, position = 0),
      Candidate("52", source = 0, position = 0),
    )
    assertEquals("50", PassthroughCameraSelector.select(cams)[CameraEye.LEFT])
  }

  @Test fun semTagDeOrigem_usaSoPosicao_semSobrescrever() {
    val cams = listOf(
      Candidate("50", source = null, position = 0),
      Candidate("51", source = null, position = 1),
      Candidate("70", source = null, position = 0),
    )
    assertEquals(
      mapOf(CameraEye.LEFT to "50", CameraEye.RIGHT to "51"),
      PassthroughCameraSelector.select(cams),
    )
  }

  @Test fun origemConhecidaMasNenhumaPassthrough_retornaVazio() {
    val cams = listOf(
      Candidate("1", source = 1, position = null),
      Candidate("70", source = 3, position = 0),
    )
    assertTrue(PassthroughCameraSelector.select(cams).isEmpty())
  }

  @Test fun posicaoDesconhecida_ehIgnorada() {
    val cams = listOf(Candidate("50", source = 0, position = 7))
    assertTrue(PassthroughCameraSelector.select(cams).isEmpty())
  }

  @Test fun listaVazia() {
    assertTrue(PassthroughCameraSelector.select(emptyList()).isEmpty())
  }
}
