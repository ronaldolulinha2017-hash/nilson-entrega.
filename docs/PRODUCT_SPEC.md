# Nilson Entrega — Especificação do Produto

## Visão geral
Aplicativo Android para gestão de entregas de um depósito de água, gás e produtos relacionados. Haverá dois perfis: ADM e entregador. Cada pessoa terá login individual.

## Usuários iniciais
- 3 administradores (proprietário e dois funcionários).
- 4 entregadores.
- Registrar qual administrador realizou cada ação administrativa.

## Tela inicial do ADM
- Abrir diretamente no mapa com os quatro entregadores.
- Mostrar nome, disponibilidade (disponível, ocupado ou offline) e horário da última atualização GPS.
- Exibir todos os entregadores mesmo sem entrega ativa.
- Seleção manual do entregador pelo ADM, considerando proximidade; não atribuir automaticamente.
- Compartilhamento de localização durante o turno, com aviso persistente do Android quando necessário.

## Turnos e localização
- Entregador inicia e encerra o turno.
- GPS preferencialmente ativo apenas durante o turno.
- Registrar início/fim do turno e histórico.
- Considerar permissões de localização em segundo plano, serviço em primeiro plano e otimizações de bateria do Android; não prometer rastreamento contínuo quando o sistema operacional o restringir.

## Entregas
O pedido deve registrar cliente, telefone, endereço completo, bairro, referência, localização, produtos e quantidades, total, valor a cobrar, forma de pagamento, observações e entregador escolhido.
- ADM cria a entrega e seleciona manualmente o entregador.
- Entregador recebe notificação e aceita ou recusa.
- Recusa exige justificativa e avisa o ADM para redistribuição.
- Estados: aguardando aceite, aceita, a caminho, concluída, recusada e cancelada.
- Entregador conclui a entrega e informa valores recebidos e forma de pagamento.
- Dinheiro: informar valor recebido e calcular troco.
- Formas: dinheiro, Pix, cartão e já pago no depósito.
- Navegação pelo mapa do app e opção de abrir rota no Google Maps.

## Clientes
- Cadastrar automaticamente o cliente no primeiro pedido.
- Pesquisar por nome ou telefone.
- Guardar endereços, histórico de compras e observações.

## Produtos e catálogo
- Gás.
- Água em fardos de 1,5 L e 6 L (unidades por fardo configuráveis).
- Água 500 ml em fardo de 12 unidades, com gás e sem gás como produtos separados.
- Galões de água de 20 L e 10 L.
- Carvão, gelo, bomba elétrica, bomba manual, regulador de gás, mangueira e abraçadeiras.
- Cada produto terá estoque, preço de venda, custo de compra, quantidade vendida, histórico e alerta de estoque baixo.

## Vasilhames e trocas
- Controlar botijões e galões retornáveis de 20 L e 10 L.
- Registrar unidades cheias que saem, vazias recebidas, vendas sem troca e saldo de cheios/vazios.
- Histórico por entregador.
- Não presumir caução, propriedade ou preço de vasilhame sem definição do negócio.

## Estoque do depósito e do veículo
- Entradas, saídas, ajustes manuais, histórico, contagem e alertas.
- No início do turno, registrar estoque carregado por entregador/veículo (ex.: botijões cheios, galões, fardos e acessórios).
- Vendas reduzem o estoque do veículo; trocas reduzem cheios e acrescentam vazios.
- No retorno, registrar sobras e vasilhames; ADM confere diferenças.
- Painel do entregador mostra estoque, vendas, vazios, valores recebidos e devoluções.

## Caixa e financeiro
- Separar total de vendas do dinheiro que o entregador deve prestar contas.
- Distinguir vendas pagas no depósito das cobranças feitas na entrega.
- Fechamento diário por entregador: quantidade de entregas, dinheiro, Pix, cartão, valores pagos no depósito e pendências.
- ADM aprova ou sinaliza divergências.
- Relatórios diários, semanais e mensais: faturamento, vendas por produto, meios de pagamento, desempenho por entregador, pendências e lucro calculado com base nos custos.

## Conversas
- Chat individual em tempo real entre ADM e entregador.
- Notificações, histórico, compartilhamento de informações da entrega/localização e avisos rápidos (ex.: levar mais dois botijões).

## Identidade e experiência
- Nome: Nilson Entrega.
- Visual moderno e profissional, inspirado na facilidade de uso de apps de entrega.
- Mapa como tela inicial do ADM.
- Botões grandes e ações rápidas, priorizando uso em celular.

## Arquitetura técnica planejada
- Android nativo com Kotlin e Jetpack Compose.
- Firebase Authentication para contas.
- Cloud Firestore para dados em tempo real.
- Firebase Cloud Messaging para notificações.
- Google Maps SDK para mapas.
- Serviço Android em primeiro plano para GPS durante o turno.

## Etapas de desenvolvimento
1. Estrutura Android, navegação, autenticação e perfis.
2. Mapa ADM e localização dos entregadores.
3. Pedidos, atribuição manual, aceite/recusa e notificações.
4. Clientes, catálogo, pagamentos e histórico.
5. Estoque, trocas, turnos e conciliação.
6. Financeiro, chat e relatórios.

## Pendências antes de produção
- Definir preços, custos, depósitos/cauções e regras comerciais.
- Criar/configurar projetos Firebase e Google Maps e respectivas credenciais.
- Definir política de permissões, retenção de localização e privacidade.
- Testar permissões, notificações, consumo de bateria e conectividade em aparelhos reais.
