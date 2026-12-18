# Criador de Widget v1

App Android nativo, Kotlin, sem servidor próprio. Crie modelos, personalize a aparência, combine fontes de dados e fixe widgets na tela inicial. Android 8+.

## Recursos
- Modelos salvos localmente: criar, editar, excluir, adicionar à tela inicial.
- Prévia, cor de fundo e texto, opacidade, fonte e redimensionamento pelo launcher.
- Relógio, bateria/temperatura, texto, próximo evento da agenda.
- Mídia em reprodução (Spotify e outros), anterior/tocar/pausar/próxima.
- Notificações do aplicativo escolhido, atalho pelo título.
- Não usa Internet, não armazena notificações nem as envia a terceiros. Acesso a notificações e agenda é opcional, concedido pelo usuário.
- Google Keep pessoal: ainda não integrado.

## Testar
Abra no Android Studio ou use JDK 17, SDK 35 e Gradle 8.9: `gradle :app:assembleDebug`.
No Android, autorize notificações e agenda apenas se usar essas fontes. Adicione pelo editor ou pelo menu do launcher. Selecione um modelo quando solicitado. Redimensione na tela inicial. Atualizações de mídia/notificações por eventos; bateria/agenda podem ter atraso sem o serviço conectado. O relógio usa TextClock.

## GitHub Actions
Destino pretendido: organização rimonierapps, repositório público criador-de-widget.
O workflow compila, roda lint, salva o artefato, cria release por build, envia APK e alerta de falha via Telegram. Configure os secrets de Actions TELEGRAM_TOKEN e TELEGRAM_CHAT_ID com acesso ao repositório. Atenção: no GitHub Free, secrets de organização podem ser usados por repositórios públicos; a política da organização pode limitar o acesso. Nunca coloque valores no código ou logs.
A versão inicial usa APK debug; o certificado de debug de runners efêmeros pode variar. Para instalar atualizações sobre builds anteriores, configure assinatura persistente segura em versão posterior ou mantenha um keystore privado. Não desinstale sem exportar os dados que precisar conservar.
