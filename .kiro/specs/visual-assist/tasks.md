# Plano de Implementação — App de Assistência Visual

- [x] 1. Estrutura base do projeto Spatial SDK
  - Configurar `build.gradle.kts`, `settings.gradle.kts`, `libs.versions.toml`, wrapper Gradle 9.4.1
  - Criar `AndroidManifest.xml` com permissões de câmera, passthrough, áudio
  - Validar build vazio com `./gradlew :app:assembleDebug` na distrobox quest-dev
  - _Requisitos: 8.1, 8.2_

- [x] 2. Activity e ciclo de vida
  - [x] 2.1 Implementar `VisualAssistActivity` estendendo `AppSystemActivity`
    - VRFeature, cena mínima, enablePassthrough(true), passthrough-contextual no manifest
    - _Requisitos: 1.5_
  - [x] 2.2 Fluxo de permissões de câmera com feedback por áudio
    - Solicitar CAMERA/HEADSET_CAMERA, tratar negação com retry
    - _Requisitos: 1.1, 1.2_

- [x] 3. Acesso à câmera (Passthrough Camera API)
  - [x] 3.1 Implementar `CameraController` sobre Camera2
    - Selecionar câmera de passthrough via vendor tags; escolher 1280x960 da lista
    - _Requisitos: 1.3, 1.4_
  - [x] 3.2 Entrega de frames + metadados (intrínsecos, pose, timestamp) via callback
    - Buffer de 1 frame, formato YUV420 → conversão para RGB/bitmap
    - _Requisitos: 1.3_

- [ ] 4. Sistema de áudio
  - [x] 4.1 Implementar `AudioFeedbackManager` com fila/prioridade/debounce/verbosidade
    - `AnnouncementQueue` (lógica pura testada). Ver descoberta: Quest não tem TTS do sistema.
    - _Requisitos: 5.1, 5.3, 5.4_
  - [x] 4.1b Integrar TTS OFFLINE (sherpa-onnx VITS/Piper pt-BR) + AudioTrack
    - Substitui android.speech.tts (não funciona no Quest). Modelo em assets/tts/.
    - _Requisitos: 5.1_
  - [ ] 4.2 Áudio espacial via Spatial SDK (beep direcional) — requer asset .wav mono 48kHz
    - _Requisitos: 5.2_
  - [x] 4.3 Testes unitários da fila e do debounce
    - _Requisitos: 5.4_
  - [~] 4.4 Reduzir a latência da fala inicial (PARCIAL)
    - Medido no Quest (logs `TTS pronto ... carga=` e `fala: N caracteres, síntese=`):
      carga do modelo de voz 1,9–3,1 s (varia); síntese ~20–25 ms/caractere; o
      tutorial (197 caracteres) leva ~3,7 s para sintetizar antes do 1º som.
    - [x] Cópia do `espeak-ng-data` (~18 MB, 1ª execução): buffer de 64 KB e cópia
      atômica (pasta `.tmp` renomeada no fim). Medido: 0,7–0,8 s (3 rodadas). Antes,
      uma interrupção deixava pasta parcial que passava por válida; VALIDADO no Quest
      (interrupções em 0,4–1,6 s → só o `.tmp`; reabrir refaz a cópia, 355 arquivos).
    - [ ] Fala por trechos (`generateWithCallback`) — TENTADA E REVERTIDA (02/12):
      reduziu o 1º som do tutorial de ~3,7 s para ~0,3 s, mas no Quest a maioria
      das falas seguintes saía MUDA (AudioFlinger recebia os frames, posição de
      reprodução não avançava; nenhum erro no log). Causa não identificada. Lições:
      (a) o JNI exige no callback o método exato `invoke([F)Ljava/lang/Integer;` —
      lambda Kotlin vira classe sintética só com a ponte genérica → `NoSuchMethodError`
      e aborto nativo; usar `object : (FloatArray) -> Int`; (b) com buffer grande, o
      `stop()` cortava o fim da fala; (c) pré-buffer e um AudioTrack por fala não
      resolveram o mudo. Versão experimental guardada fora do repo (não versionada).
    - Próximas ideias (não testadas): frase inicial curta separada do tutorial;
      dividir em frases e sintetizar cada uma com `generate()` (caminho estável);
      avaliar `numThreads`.
    - _Requisitos: 5.1_
  - [ ] 4.5 Velocidade da fala ajustável pelo usuário (IDEIA — registrada em 11/11)
    - Hoje é fixa: `speed = 0.82f` em `SherpaTtsEngine.speak` (veio de feedback do
      usuário: 1.0 → 0.9 → 0.82, "um pouquinho mais lenta"). Cada pessoa tem um ritmo
      de escuta e leitores de tela costumam permitir esse ajuste.
    - Esboço: campo `speechSpeed` em `Settings` (persistido; limites por função pura,
      como `clampConfidence`; padrão 0.82). `SpeechEngine.speak(text, pan, onDone)` hoje
      não recebe velocidade, então a interface precisa de um parâmetro/propriedade.
      Aplicar em runtime via `settings.observe`, como verbosidade e limiar.
    - Ponto principal (acessibilidade): precisa dar para ajustar SEM enxergar o painel,
      por exemplo com uma entrada do controle (direções do analógico, ainda livres;
      a definir) e confirmação falada na nova velocidade, além do controle em Ajustes
      no painel. Incluir no tutorial e no mapeamento de `AppAction`.
    - A definir: faixa (ex.: 0.6–1.2), passo, qual entrada, e se vale também para a
      dica e o tutorial.
    - Testes: limites/passos (puro) e `Settings` default/validação.
    - _Requisitos: 5.1, 5.3_

- [ ] 5. Pipeline de visão (on-device)
  - [x] 5.1 Definir `VisionDetector`, `CameraFrame`, `Detection` e `VisionPipeline`
    - Inferência em coroutine separada do render (drop de frames antigos, sem busy-loop)
    - _Requisitos: 2.2_
  - [x] 5.2 `ObjectDetector` com MediaPipe (EfficientDet-Lite0) + modelo em assets
    - Posição relativa (DirectionMapper); tradução COCO EN->PT; debounce por rótulo
    - VALIDADO no Quest: anuncia "cama à sua frente", "pessoa à sua direita", etc.
    - _Requisitos: 2.1, 2.3, 2.4_
  - [x] 5.3 `TextReader` (OCR) com ML Kit, acionado sob demanda (botão do painel)
    - Leitura via TTS (prioridade alta); "nenhum texto detectado" quando vazio; pt/en (latino)
    - _Requisitos: 3.1, 3.2, 3.3, 3.4_
  - [x] 5.4 Presença de pessoas (sem identificação)
    - Reaproveita a classe COCO "person" do EfficientDet (`Kind.PERSON`), sem
      2º modelo e sem processar rostos; `PersonPresenceTracker` (puro, 16 testes)
      conta pessoas por lado, estima proximidade pela altura da caixa e só fala
      quando algo muda. Substitui o stub `PersonDetector` (removido).
    - Primeira aparição e "pessoa próxima" são imediatas; outras mudanças exigem
      2 ciclos iguais; esquece o estado após 4 s sem ver ninguém. Fala até em
      verbosidade MINIMAL. VALIDADO no device (comportamento); o limiar de
      proximidade `NEAR_HEIGHT=0.6` é heurístico e NÃO foi calibrado com distâncias.
    - _Requisitos: 4.1, 4.2, 4.3_
  - [ ] 5.5 Distinguir o próprio braço/mão de pessoas reais (PRÓXIMA SEMANA)
    - Problema (validado no device): o COCO "person" detecta o braço/mão do usuário
      como "pessoa à esquerda/direita". Sessão de 11/11: 12 detecções, todas durante
      o teste só com os braços; 9 com confiança 0,61–0,81 e caixas altas coladas nas
      bordas. Filtros por confiança e por geometria (topo da caixa, borda inferior)
      NÃO separam — tentativa descartada e removida; fica só o log
      `pessoa conf=... box=[...] altura=...` (ObjectDetector) para diagnóstico.
    - Recomendado (decisão do usuário pendente): para caixas "grandes" (perto),
      exigir um rosto via MediaPipe BlazeFace (~230 KB); pessoas pequenas (longe)
      seguem sem exigir. Limitações: quem está muito perto e de costas não é
      anunciado; o app passa a DETECTAR rostos (só presença, sem identificar nem
      guardar) → atualizar README/PRIVACY; exige baixar o modelo.
    - Alternativas: pose landmarks (~5 MB, mais pesado); máscara pelas mãos via hand
      tracking (sem API de juntas clara no SDK e o app não guarda a pose da câmera);
      aceitar a limitação (mata o aviso de "pessoa próxima").
    - Antes de implementar: captura ROTULADA (bloco só com braços; bloco só com outra
      pessoa a ~1 m, 2 m e 3 m) para medir quanto a regra realmente separa.
    - _Requisitos: 4.1, 4.2_

- [x] 6. Descrição de cena via cloud (opcional)
  - [x] 6.1 `CloudSceneDescriber` com consentimento e detecção de conectividade
    - OpenAI-compatible (OkHttp); fallback on-device; tradução EN->PT (ML Kit)
    - _Requisitos: 6.1, 6.2, 6.3, 6.4_
  - [x] 6.2 Endpoint de prototipagem via Ramalama (config de dev)
    - config.json (editável via adb); VLM com mmproj (SmolVLM). VALIDADO no device.
    - _Requisitos: 6.1_

- [ ] 7. Configurações e privacidade
  - [x] 7.1 `SettingsStore` (verbosidade, limiar, on/off detecção, cloud on/off)
    - Persistência SharedPreferences; controles no painel; Settings puro testado
    - _Requisitos: 5.3, 6.3_
  - [x] 7.2 Não-persistência de frames e modo offline padrão (cloud OFF por default)
    - _Requisitos: 7.1, 7.2, 7.4_

- [ ] 8. Integração e validação no dispositivo
  - [x] 8.1 Deploy via `./gradlew :app:installDebug` com Quest em modo dev
    - VALIDADO no Quest 3 (Horizon OS v207): app abre, passthrough OK, TTS pt-BR fala.
    - _Requisitos: 8.3_
  - [ ] 8.2 Teste manual no headset: latência, conforto, precisão dos anúncios
    - Ajustar FPS de inferência (meta >= 10) e verbosidade
    - _Requisitos: 2.2_
  - [x] 8.3 Documentar dados que saem do dispositivo (README de privacidade)
    - `docs/PRIVACY.md`: o que é capturado/onde fica, o que é enviado no modo
      nuvem, tráfego fora da nuvem (download do modelo de tradução), telemetria
      do ML Kit e o que NÃO foi verificado (tráfego real não capturado).
    - _Requisitos: 7.3_
  - [x] 8.4 Câmera no Horizon OS v210 (o Quest foi atualizado de v207 no hiato)
    - Sintoma: "Aguardando câmera..." / "Não consegui acessar a câmera do headset".
    - Causa 1 (permissão): no v210 a câmera virou `AVATAR_CAMERA` + `HEADSET_CAMERA`.
      Só com `CAMERA` (que o sistema mapeou para `AVATAR_CAMERA`) o app via apenas a
      câmera 1 (avatar). Exigir `horizonos.permission.HEADSET_CAMERA`
      (`hasCameraPermission`); o app agora pede só ela (privilégio mínimo).
    - Causa 2 (seleção): o v210 expõe câmeras 60 e 70 com `camera_source=3` e
      `position=0`; o código ignorava o `camera_source` e o olho esquerdo seria
      sobrescrito. `PassthroughCameraSelector` (puro, 7 testes com valores reais do
      `dumpsys media.camera`): só `camera_source=0`, primeira por olho vence.
    - Falha de `initialize()` agora é logada (antes era engolida).
    - VALIDADO no Quest 3 (v210): câmeras {LEFT=50, RIGHT=51}, 1280x960, detecção ok.
      A `HEADSET_CAMERA` foi concedida via `adb pm grant` (com autorização).
    - [ ] PENDENTE: pedido de permissão numa instalação NOVA. Neste aparelho, pedir a
      `HEADSET_CAMERA` com a `AVATAR_CAMERA` já concedida fazia a janela fechar
      sozinha (~0,4 s) e voltar "negado". O pedido só da `HEADSET_CAMERA` não foi
      testado do zero (exige `pm clear`). Caminho manual: Configurações do headset →
      permissões de apps → câmeras do headset.
    - _Requisitos: 1.1, 1.2, 1.3_
  - [ ] 8.3b Pendências de privacidade levantadas pela 8.3
    - [x] `SceneTranslator` só é criado quando a nuvem está ativa (antes era criado
      em toda abertura e baixava o modelo na 1ª execução, mesmo offline — Req. 7.4).
      VALIDADO no Quest: após `pm clear` com `cloudEnabled=false`, 0 logs do tradutor e
      sem a pasta do modelo; com `cloudEnabled=true`, modelo baixado na abertura.
      `toPortuguese` agora garante o modelo antes de traduzir (cai para o texto em
      inglês se não houver rede na 1ª vez).
    - HTTPS obrigatório fora de LAN (remover `usesCleartextTraffic` na publicação).
    - Capturar o tráfego do app no Quest para validar o `PRIVACY.md`.
    - _Requisitos: 7.2, 7.3, 7.4_

- [~] 9. Controle acessível por gestos/botões
  Motivação: o usuário-alvo (deficiente visual) não consegue usar os botões do
  painel (precisam de visão para mirar). Os botões do painel continuam para
  depuração; a via de uso real é por controle físico (feito) e microgestures
  (pendente). Estratégia: validar primeiro por botões (mais confiável), depois
  migrar o mesmo fluxo para microgestures.
  - [x] 9.1 `AppAction` + `ButtonActionMapper` (lógica pura, testável)
    - Enum `AppAction` (DESCRIBE_SCENE, READ_TEXT, TOGGLE_DETECTION, REPEAT_LAST,
      TUTORIAL, CLOSE_APP). Mapper puro bit→ação, 7 testes JUnit. A mesma base
      serve para microgestures depois.
    - _Requisitos: R9_
  - [ ] 9.2 `GestureInputController` (microgestures) — PENDENTE
    - Registrar listener no `MicrogesturesSystem.addListener { state, isFist -> }`;
      traduzir com um `GestureActionMapper` análogo; remover no `onDestroy`.
    - _Requisitos: R9_
  - [x] 9.3 Integração na Activity + confirmação por voz
    - `ButtonInputSystem` (SystemBase, edge detection via `Controller.buttonState`)
      → `runAction()`. Confirmação falada por ação; REPEAT_LAST guarda a última
      fala (OCR/descrição/toggle). VALIDADO no device.
    - _Requisitos: R9, 5.1_
  - [x] 9.4 Tutorial de voz interativo (onboarding acessível)
    - Modo tutorial: cada botão só ANUNCIA sua função (não executa) até praticar
      todos. Fala como locução única pausada (contorna a fila curta). Durante o
      tutorial, detecções são silenciadas. Roda só na 1ª abertura
      (`onboardingDone`); depois, dica curta. Rechamável pelo clique do analógico
      esquerdo e por botão "Ouvir tutorial" em Ajustes. VALIDADO no device.
    - _Requisitos: R9_
  - [x] 9.5 Botões físicos do controle (via principal atual)
    - A→descrever · X→ler texto · B→liga/desliga detecção · Y→repetir ·
      analógico esq.→tutorial · analógico dir.→fechar (confirmação dupla).
      Gatilhos evitados (conflitam com seleção de UI). VALIDADO no device.
    - _Requisitos: R9_
  - [x] 9.5b HUD de acionamento no painel
    - Topo do painel mostra "Botão X → Ação" a cada acionamento (feedback visual
      imediato, independente do TTS). VALIDADO no device.
  - [ ] 9.6 Migrar o fluxo para microgestures e validar no device — PENDENTE
    - _Requisitos: R9_
