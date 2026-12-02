# Assistente Visual — Meta Quest 3

Aplicativo de realidade mista para **Meta Quest 3/3S** que auxilia pessoas com
deficiência visual. Usa as câmeras frontais do headset (Passthrough Camera API)
para executar visão computacional **on-device** e descrever o ambiente por
**voz em português** (TTS offline).

Projeto de pesquisa (Ciência da Computação) · Autor: Daniel Lima
Repositório: https://github.com/danielslz/quest-assist-app

## Funcionalidades

Implementadas ✅
- **Passthrough + câmera frontal** (Passthrough Camera API, 1280×960, intrínsecos da lente)
- **Detecção de objetos** on-device (MediaPipe EfficientDet-Lite0) com posição
  relativa ("cadeira à sua esquerda") e rótulos em português
- **Presença de pessoas**: anuncia quantas e de que lado ("Duas pessoas: uma à
  esquerda e uma à direita"), avisa quando uma está **próxima**, e não repete
  enquanto nada muda — só presença, sem identificar ninguém
- **Leitura de texto (OCR)** sob demanda (ML Kit) — botão "Ler texto" lê placas,
  letreiros e rótulos por voz
- **Descrição de cena** sob demanda via LLM multimodal (opt-in): botão "Descrever"
  envia o frame a um endpoint OpenAI-compatible, traduz para pt (offline) e lê;
  com fallback offline (objetos detectados) quando sem rede
- **Voz offline em pt-BR** (sherpa-onnx VITS/Piper) — o Quest não tem TTS de sistema
- **Controle acessível por botões do controle** — acionar as funções sem precisar
  mirar nos botões do painel (A descrever, X ler texto, B liga/desliga detecção,
  Y repetir, analógicos para tutorial/fechar), com confirmação por voz e um
  **tutorial interativo** falado
- **Fila de áudio inteligente**: prioridade, debounce, descarte de anúncios
  obsoletos (TTL) e seleção por relevância (não fala demais)
- **Painel de debug** com a câmera + bounding boxes (preview fluido) e botões
- **Configurações**: verbosidade, limiar de confiança, ligar/desligar detecção
  (persistidas); modo cloud desligado por padrão
- **Hand tracking** (funciona sem controllers) · **100% offline** · sem persistir frames

Planejadas ⏳
- **Microgestures** (toque/deslize do polegar) reaproveitando o fluxo de ações já
  pronto — alternativa sem controle ao acionamento por botões.
- Áudio espacial (beep direcional) e empacotamento/publicação.
  Ver roadmap em `docs/TECHNICAL.md`.

## Documentação
- **Técnica (arquitetura, tecnologias, roadmap)**: [`docs/TECHNICAL.md`](docs/TECHNICAL.md)
- **Privacidade (dados que saem do dispositivo)**: [`docs/PRIVACY.md`](docs/PRIVACY.md)
- **Continuidade (retomar em outra máquina / Kiro IDE)**: [`docs/CONTINUITY.md`](docs/CONTINUITY.md)
- **Para agentes de IA**: [`AGENTS.md`](AGENTS.md)
- Specs: [`.kiro/specs/visual-assist/`](.kiro/specs/visual-assist/) (requirements, design, tasks)
- Ambiente/convenções/build: [`.kiro/steering/`](.kiro/steering/)

## Requisitos de runtime
- Meta Quest 3 / 3S com Horizon OS **v74+** (Passthrough Camera API); validado no **v210**
- Permissão **"câmeras do headset"** (`horizonos.permission.HEADSET_CAMERA`). No v210,
  só a permissão de câmera comum libera apenas a câmera de avatar, e o app não abre a
  câmera. Se a janela de permissão não aparecer, conceda pelas configurações do headset
  (ou, em desenvolvimento, `adb shell pm grant com.pesquisa.visualassist horizonos.permission.HEADSET_CAMERA`).
- Conta de desenvolvedor Meta + modo desenvolvedor ativo no headset

## Ambiente de desenvolvimento (Aurora/uBlue imutável)
Toolchain vive em distroboxes (nada instalado no host imutável):
- `quest-dev` (Ubuntu 24.04): JDK 17, Android SDK/NDK 27, Gradle, Spatial Editor CLI
- `quest-ml` (Ubuntu 24.04 + GPU): conversão/teste de modelos

## Como buildar e implantar
```bash
# Build debug (APK)
distrobox enter quest-dev -- bash -lc 'cd ~/Projetos/quest-assist-app && ./gradlew :app:assembleDebug'

# Deploy no Quest (modo dev + USB autorizado)
distrobox enter quest-dev -- bash -lc 'cd ~/Projetos/quest-assist-app && ./gradlew :app:installDebug'

# Testes unitários
distrobox enter quest-dev -- bash -lc 'cd ~/Projetos/quest-assist-app && ./gradlew :app:testDebugUnitTest'
```
`adb` roda no host; verifique o headset com `adb devices`.

## Modelos (não versionados — baixar)
- **TTS pt-BR** → `app/src/main/assets/tts/` (model.onnx, tokens.txt, espeak-ng-data/):
  baixe `vits-piper-pt_BR-*` dos releases do sherpa-onnx. Sem ele o app não fala.
- **Detecção de objetos** → `app/src/main/assets/models/efficientdet_lite0.tflite`:
  baixe do MediaPipe (object_detector/efficientdet_lite0).

## Privacidade
Imagens da câmera não são persistidas; a detecção de pessoas é apenas de
presença (sem identificação) — conforme LGPD e política de dados da Meta.

O núcleo (objetos, OCR, voz) roda no headset, sem enviar imagens. O envio de um
frame a um endpoint de LLM só acontece com a **nuvem ativada (opt-in)** e quando
o usuário pede "Descrever". Ressalvas: com a nuvem ligada, o modelo de tradução
EN→PT é baixado na primeira vez; e o ML Kit (OCR e tradução) pode enviar
diagnósticos ao Google.
Detalhes, limites e pendências em [`docs/PRIVACY.md`](docs/PRIVACY.md).

## Estado
Validado no Quest 3: câmera (passthrough) → detecção de objetos, OCR e descrição
de cena via LLM → voz pt-BR; controle acessível por botões do controle com
tutorial falado. Próximo: acionamento por microgestures. Detalhes e roadmap em
`docs/TECHNICAL.md`; retomada do desenvolvimento em `docs/CONTINUITY.md`.

## Licença
Distribuído sob a licença **MIT** — veja [`LICENSE`](LICENSE). Você pode usar,
modificar e redistribuir livremente, mantendo o aviso de copyright.

Dependências de terceiros mantêm suas próprias licenças (todas permissivas):
Meta Spatial SDK (MIT nos samples), MediaPipe (Apache 2.0), sherpa-onnx (Apache 2.0),
modelo de voz Piper pt-BR e EfficientDet-Lite (ver licenças dos respectivos projetos).
