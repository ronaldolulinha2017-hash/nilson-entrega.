# Configuração do Firebase — Nilson Entrega

A autenticação foi preparada no código, mas ainda não está ativa. Para ativar:

1. Acesse https://console.firebase.google.com/ e crie um projeto chamado Nilson Entrega.
2. Adicione um aplicativo Android com o identificador exato: `br.com.nilsonentrega`.
3. Baixe o arquivo `google-services.json`.
4. Coloque esse arquivo na pasta `app/` do projeto (não publique esse arquivo no repositório público).
5. No Firebase Console, abra Authentication > Sign-in method e habilite E-mail/senha.
6. Cadastre individualmente os três administradores e os quatro entregadores.
7. Depois implementaremos a leitura do perfil autorizado no banco de dados para que o tipo de acesso não seja escolhido livremente na tela de login.

## Segurança importante
O aplicativo não deve permitir que a pessoa escolha ser ADM na tela de entrada. O papel (ADM ou entregador) será definido no cadastro seguro do usuário no banco de dados. As permissões também deverão ser protegidas pelas regras do Firestore.

## Situação atual
A tela de login e a chamada ao Firebase estão preparadas. Sem o arquivo de configuração e sem contas cadastradas no Firebase, o login real não funcionará.
