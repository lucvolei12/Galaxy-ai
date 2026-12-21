# Arquitetura inicial

## Camadas

- **Interface:** Jetpack Compose em `MainActivity.kt`.
- **Motor local:** `AssistantEngine.kt`, responsável por reconhecer comandos simples sem rede.
- **Sistema Android:** intents explícitas para abrir páginas de Configurações e aplicativos conhecidos.
- **Testes:** testes unitários do motor local em `app/src/test`.

## Privacidade

O manifesto não declara permissão de internet, microfone, contatos, SMS ou localização. Os comandos atuais são executados localmente. A abertura de aplicativos e telas do sistema é feita por intents do Android.

## Integração futura de IA local

Um modelo local deverá ser opcional, com download/importação pelo usuário, sem ser embutido no APK. Antes de escolher um modelo, medir:
- tamanho do arquivo e espaço ocupado;
- RAM máxima e RAM livre durante a inferência;
- tempo até a primeira resposta e tokens por segundo;
- temperatura e estabilidade em sessões prolongadas.

O aplicativo deve continuar oferecendo os comandos básicos mesmo quando nenhum modelo estiver instalado.
