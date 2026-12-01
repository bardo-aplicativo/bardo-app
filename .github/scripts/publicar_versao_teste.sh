#!/usr/bin/env bash
# Publica os APKs de teste como uma versão numerada (teste-1, teste-2...) na página Releases,
# com a descrição das mudanças desde a versão anterior. Cada versão traz dois arquivos: o app
# completo e o "Bardo Afinador", que só tem o afinador (CLAUDE.md, seção 14).
set -euo pipefail

numero=$(( $(gh release list --repo "$REPO" --limit 1000 --json tagName --jq 'map(select(.tagName | startswith("teste-"))) | length') + 1 ))
tag="teste-$numero"
apk="bardo-teste-$numero.apk"
apk_afinador="bardo-afinador-teste-$numero.apk"
data=$(TZ=America/Sao_Paulo date '+%d/%m/%Y às %Hh%M')
data_curta=$(TZ=America/Sao_Paulo date '+%d/%m/%Y')
ultima_mudanca=$(git log -1 --format=%s)

cp app/build/outputs/apk/debug/app-debug.apk "$apk"
cp app/build/outputs/apk/afinador/app-afinador.apk "$apk_afinador"

# Lista dos Pull Requests que entraram desde a versão de teste anterior.
mudancas=$(gh api "repos/$REPO/releases/generate-notes" \
  -f tag_name="$tag" -f target_commitish="$GITHUB_SHA" --jq .body \
  | sed -e "s/^## What's Changed/## O que mudou desde a versão anterior/" \
        -e 's/^\*\*Full Changelog\*\*:/**Comparação completa:**/' \
        -e 's/^## New Contributors/## Novos participantes/' \
        -e 's/ made their first contribution in / contribuiu pela primeira vez em /' \
        -e 's/^\* \(.*\) by @\([^ ]*\) in /* \1, por @\2, em /')

{
  echo "Versão de teste gerada automaticamente em $data, a partir da \`main\` (commit \`${GITHUB_SHA::7}\`). Todos os testes automáticos passaram antes da publicação."
  echo
  echo "**Última mudança:** $ultima_mudanca"
  echo
  echo "## Como instalar"
  echo
  echo "Esta versão tem **dois arquivos** em **Assets**, logo abaixo:"
  echo
  echo "- \`$apk\`: o app completo (cadastro, login, questionário e tela inicial)."
  echo "- \`$apk_afinador\`: o **Bardo Afinador**, que abre direto no afinador, sem contas. Ele tem outro nome e pode ficar instalado ao lado do app completo."
  echo
  echo "1. Baixe o arquivo que você quer testar."
  echo "2. No celular (Android 8.0 ou mais novo), abra o arquivo e permita instalar apps de fontes desconhecidas, se o celular pedir."
  echo "3. Se uma versão de teste anterior do **mesmo** app estiver instalada, **desinstale antes**: cada versão sai com uma assinatura diferente."
  echo "4. Ao abrir o app, permita o uso do microfone."
  echo
  echo "Roteiro do teste com violão: [docs/teste-tarsos.md](https://github.com/$REPO/blob/main/docs/teste-tarsos.md)"
  echo
  echo "$mudancas"
} > notas.md

gh release create "$tag" "$apk" "$apk_afinador" \
  --repo "$REPO" \
  --target "$GITHUB_SHA" \
  --title "Bardo teste $numero ($data_curta)" \
  --notes-file notas.md \
  --prerelease

echo "Publicada a versão $tag: https://github.com/$REPO/releases/tag/$tag" | tee -a "$GITHUB_STEP_SUMMARY"
