# Roteiro do projeto

## Implementado no código
- [x] Projeto Android Kotlin + Jetpack Compose.
- [x] Interface de conversa em português, com tema escuro roxo/azul.
- [x] Histórico local persistente.
- [x] Memórias locais que podem ser guardadas, consultadas e apagadas.
- [x] Comandos locais de saudação, hora, data e contas simples.
- [x] Atalhos para configurações e aplicativos.
- [x] Preparação de alarmes e temporizadores pelo Relógio do Android.
- [x] Abertura de discador e SMS para confirmação manual.
- [x] Reconhecimento de voz e leitura em voz alta através dos serviços do Android.
- [x] Runtime llama.cpp para inferência GGUF local, com importação pelo seletor de arquivos.
- [x] Carregamento automático do modelo importado em aberturas posteriores.
- [x] Testes unitários iniciais e GitHub Actions para testar e gerar APK.

## Validação ainda necessária
- [ ] Instalar o APK em Galaxy A06 real.
- [ ] Confirmar abertura, permissão/serviço de voz e leitura em português.
- [ ] Baixar, importar e carregar o modelo Qwen 0.5B GGUF.
- [ ] Medir RAM livre, temperatura e velocidade durante a geração.
- [ ] Confirmar criação de alarmes e temporizadores em versão Samsung do Relógio.
- [ ] Confirmar que discador e SMS abrem corretamente e pedem confirmação.

## Melhorias futuras
- [ ] Opção para remover modelo e liberar armazenamento.
- [ ] Botão para interromper geração quando o modelo estiver respondendo.
- [ ] Melhorias de acessibilidade, ícone e tela de configurações.
- [ ] Exportar/importar histórico e memórias.
- [ ] Otimizar contexto e threads com base em medições reais no Galaxy A06.
- [ ] Preparar versão de lançamento assinada pelo proprietário.

## Regras do projeto
- Sem APIs pagas, assinatura, cartão ou servidor obrigatório.
- Preferir funcionamento offline sempre que possível.
- Não pedir permissões sem necessidade.
- Não afirmar que recursos foram testados em aparelho real sem teste físico.
- O projeto não é afiliado à Samsung e não integra funcionalidades proprietárias da Galaxy AI.
