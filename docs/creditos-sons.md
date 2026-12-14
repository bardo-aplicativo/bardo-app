# Créditos dos sons

Os sons que o Bardo toca ficam em `ui/src/commonMain/sounds/` e vão dentro do APK e do site
(`files/sounds/`, `ui/build.gradle.kts`). A GPL-3.0 do Bardo cobre o código; **cada som mantém a
licença dele** (CLAUDE.md, seção 4). Escolhidos em 2026-12-14 (CLAUDE.md, seção 11).

Todos foram convertidos para WAV mono, 22050 Hz, 16 bits, cortados e com o volume ajustado
(ffmpeg). Nenhum foi gerado por IA.

## Violão (as notas do Mi menor)

| Arquivo | Origem |
|---|---|
| `guitar_e2.wav`, `guitar_b2.wav`, `guitar_e3.wav`, `guitar_g3.wav`, `guitar_b3.wav`, `guitar_e4.wav` | `samples/guitar-acoustic/` (E2, B2, E3, G3, B3, E4) de **tonejs-instruments**, de Nicholaus P. Brosowsky (https://github.com/nbrosowsky/tonejs-instruments), feitas a partir das gravações de violão do **University of Iowa Electronic Music Studios** (Musical Instrument Samples). |

- **Licença: Creative Commons Atribuição 3.0 (CC BY 3.0)**, https://creativecommons.org/licenses/by/3.0/.
  Pode usar e modificar, inclusive com fins comerciais, **desde que o crédito apareça**.
- Modificações feitas pelo Bardo: 3 segundos de cada nota, com o fim suavizado (0,5 s) e o volume
  ajustado. O rasgueado do Mi menor é a mistura das seis notas, uma 18 ms depois da outra
  (`ChordSounds.mixStrum`).
- `⏳ PENDENTE`: uma tela de créditos dentro do app (por exemplo no menu, ao lado de "Perguntas
  frequentes"). Até lá, o crédito fica neste arquivo, que vai junto com o código.

Texto do crédito, para a tela que vier:

> Sons de violão: University of Iowa Electronic Music Studios, editados por Nicholaus P. Brosowsky
> (tonejs-instruments), licença CC BY 3.0.

## Trilha do "Tocar junto"

| Arquivo | Origem |
|---|---|
| `groove_kick.wav` | Bumbo, `Membranophones/Struck Membranophones/Bass Drum 1/BDrumNew_hit_v5_rr1_Sum.wav` |
| `groove_snare.wav` | Caixa, `Membranophones/Struck Membranophones/Snare Drum, Modern 1/Snare2_HitSN_v5_rr1_Mid.wav` |
| `groove_shaker.wav` | Chocalho, `Idiophones/Struck Idiophones/Shaker, Small/Mid_ShakerDouble_Down_rr1.wav` |
| `groove_count.wav` | Claves (a contagem 1, 2, 3, 4), `Idiophones/Struck Idiophones/Claves/Claves1_Hit_v2_rr1_Mid.wav` |
| `ui_complete.wav` | Arpejo de glockenspiel (Dó, Sol, Dó), feito com `Idiophones/Struck Idiophones/Glockenspiel/glock_medium_C5_01.wav`, `G5_01` e `C6_01` |

- Origem: **Versilian Community Sample Library (VCSL)**, de Versilian Studios
  (https://github.com/sgossner/VCSL).
- **Licença: CC0 1.0 (domínio público)**. Não pede crédito; fica registrado aqui mesmo assim.

## Sons da interface

| Arquivo | Origem |
|---|---|
| `ui_tap.wav` | `select_001.ogg` |
| `ui_correct.wav` | `confirmation_001.ogg` |
| `ui_wrong.wav` | `error_006.ogg` |
| `ui_star.wav` | `glass_001.ogg` |

- Origem: **Interface Sounds 1.0, de Kenney** (https://kenney.nl/assets/interface-sounds).
- **Licença: CC0 1.0 (domínio público)**: "free to use in personal, educational and commercial
  projects". O crédito a Kenney não é obrigatório.

## Para trocar um som

Troque só o arquivo em `ui/src/commonMain/sounds/`, com o mesmo nome, em WAV de 16 bits
(mono, 22050 Hz). O teste `ChordSoundsTest` confere que todo som abre, e que o próprio app ouve o
violão como um Mi menor certo. Registre a origem e a licença nesta página, no mesmo PR.
