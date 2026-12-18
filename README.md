# Criador de Widget v3

App Android nativo, Kotlin, sem servidor próprio. Crie modelos, personalize a aparência, combine fontes de dados e fixe widgets na tela inicial. Android 8+.

## Recursos
- Modelos salvos localmente: criar, editar, excluir, adicionar à tela inicial.
- Prévia, cor de fundo e texto, opacidade, fonte e redimensionamento pelo launcher.
- Relógio, bateria/temperatura, texto, próximo evento da agenda.
- Mídia em reprodução (Spotify e outros), anterior/tocar/pausar/próxima.
- Notificações do aplicativo escolhido, atalho pelo título.
- Não usa Internet, não armazena notificações nem as envia a terceiros. Acesso a notificações e agenda é opcional, concedido pelo usuário.
- Google Keep pessoal: ainda não integrado.

## V3 — vinculação à tela inicial
- Adicionar pelo menu de widgets abre a seleção de modelos salvos.
- Cada instância guarda o identificador do próprio modelo; editar o modelo atualiza todos os widgets ligados a ele.
- Se o launcher ignorar a tela de configuração ou não entregar o retorno de fixação, o widget mostra "Configurar widget" em vez de relógio e bateria. Toque para escolher. Também é possível selecionar o widget não vinculado dentro do app.
- A V3 mantém o identificador do aplicativo e o formato dos modelos. APK debug de runners diferentes pode exigir reinstalação se o certificado for distinto.

## Testar
1. Crie dois modelos distintos, por exemplo Texto (desative relógio e bateria) e Spotify (habilite mídia).
2. Adicione ambos pelo menu de widgets do Android; selecione o modelo de cada um. Se a seleção não abrir, toque no widget na tela inicial.
3. Edite um dos modelos dentro do app. Verifique que apenas os widgets ligados a ele são atualizados.
4. Adicione pelo botão Adicionar no app e confira o mesmo resultado.
5. Em um widget padrão antigo da V1 sem vínculo, toque em Configurar widget e escolha o modelo.

Abra no Android Studio ou use JDK 17, SDK 35 e Gradle 8.9: `gradle :app:assembleDebug`.
No Android, autorize notificações e agenda apenas se usar essas fontes. Adicione pelo editor ou pelo menu do launcher. Selecione um modelo quando solicitado. Redimensione na tela inicial. Atualizações de mídia/notificações por eventos; bateria/agenda podem ter atraso sem o serviço conectado. O relógio usa TextClock.

## GitHub Actions
A V3 mantém as correções da V2 e confirma a entrega ao Telegram. A ausência de secrets passa a ser erro explícito de entrega, sem impedir a publicação prévia do APK.
Destino pretendido: organização rimonierapps, repositório público criador-de-widget.
O workflow compila, roda lint, salva o artefato, cria release por build, envia APK e alerta de falha via Telegram. Configure os secrets de Actions TELEGRAM_TOKEN e TELEGRAM_CHAT_ID com acesso ao repositório. Atenção: no GitHub Free, secrets de organização podem ser usados por repositórios públicos; a política da organização pode limitar o acesso. Nunca coloque valores no código ou logs.
A versão inicial usa APK debug; o certificado de debug de runners efêmeros pode variar. Para instalar atualizações sobre builds anteriores, configure assinatura persistente segura em versão posterior ou mantenha um keystore privado. Não desinstale sem exportar os dados que precisar conservar.
