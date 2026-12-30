# Rádio Leonida

App Android com visual de **som automotivo dos anos 80** inspirado nas rádios de Miami e Leonida. São **22 estações** (`88.1` a `107.7 MHz`, grupo *In-Game Extras* ignorado) e **841 músicas** com logos **100% originais em SVG**. O player web continua no [leonida-radio-vi](https://blackdog2305.github.io/leonida-radio-vi/).

- **Site de música no ar:** https://blackdog2305.github.io/leonida-radio-vi/ (`radio-leonida/` redireciona direto para lá)
- **Baixar APK Android:** https://github.com/blackdog2305/radio-leonida/releases/latest

## Prévia

| Tela grande (PC / console) | Celular | Tela pequena (320px) |
| :---: | :---: | :---: |
| <img src="./docs/screenshots/deck-desktop.png" alt="Painel Rádio Leonida no PC" width="520" /> | <img src="./docs/screenshots/deck-mobile.png" alt="Painel Rádio Leonida no celular" width="210" /> | <img src="./docs/screenshots/deck-small.png" alt="Painel Rádio Leonida em tela pequena" width="180" /> |

### As 22 logos originais em SVG

<img src="./docs/screenshots/logos-22.png" alt="22 logos originais em SVG do Rádio Leonida" width="100%" />

Cada logo foi desenhada com silhueta, cores e tipografia própria (convertida para caminhos puros a partir de fontes OFL livres: `Chakra Petch`, `Barlow Condensed`, `Barlow` e `IBM Plex Mono`, embutidas no app — veja `LICENSES-FONTS.txt`).

## Como funciona no Android

- **Deslizar** o visor troca de estação com vibração leve e o ponteiro de frequência corre em tempo real.
- **Tocar no logo** liga ou desliga a rádio com efeito de chiado FM curto e uma música aleatória já começada.
- **Botão giratório** ajusta o volume do aparelho e do Spotify Connect.
- **Áudio pelo Spotify** (Web API via PKCE, conta Premium obrigatória).
- **YouTube Music** funciona apenas como atalho de busca para qualquer faixa.
- **Erros tratados:** sem Spotify instalado, conta sem Premium, sem internet, aparelho inativo, Client ID ausente e login vencido.

## Passo a passo do Client ID (Spotify)

1. Acesse [developer.spotify.com/dashboard](https://developer.spotify.com/dashboard) e faça login com sua conta Spotify.
2. Clique em **Create app**.
3. Em **Redirect URIs**, adicione exatamente:
   ```text
   radioleonida://callback
   ```
4. Salve, marque **Web API** e copie o **Client ID**.
5. Abra o app **Rádio Leonida**, toque em **AJUSTES**, cole o Client ID (fica salvo só no seu aparelho, nunca no código) e toque em **ENTRAR NO SPOTIFY**.

## O que foi testado e o que não foi testado

**Testado de verdade**
- Testes unitários Gradle (`testDebugUnitTest`): PKCE S256 (vetor RFC 7636), relógio de rádio com música aleatória já começada, integridade das 22 estações e 841 faixas (sem *In-Game Extras*), mapeamento de erros do Spotify e métricas de layout de `320×568dp` até `840×1200dp`.
- Build release compilado e assinado (`apksigner verify`: esquemas v2 e v3 válidos, `radio-leonida-v1.0.0.apk`, 7,4 MB).
- O GitHub Pages de `radio-leonida/` redireciona direto para [leonida-radio-vi](https://blackdog2305.github.io/leonida-radio-vi/).

**Não testado**
- Reprodução de áudio real em aparelho Android físico com conta Spotify Premium autenticada (o ambiente não possui emulador nem credenciais Spotify).
- Comportamento tátil do motor de vibração e ruído `AudioTrack` em alto-falante real.

## Compilar localmente

```bash
export RADIO_LEONIDA_KEYSTORE=/caminho/para/sua.jks
export RADIO_LEONIDA_STORE_PASS=...
export RADIO_LEONIDA_KEY_ALIAS=...
export RADIO_LEONIDA_KEY_PASS=...
gradle testDebugUnitTest assembleRelease
```

Sem as variáveis de assinatura, o build usa a chave `debug` local. Nenhum segredo, token, Client ID ou keystore é versionado.
