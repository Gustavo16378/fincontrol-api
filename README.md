# FinControl — back-end

API do FinControl (Tópicos II, UNITINS): Quarkus 3.38 com Hibernate/Panache, PostgreSQL e Keycloak 26.4.

## Requisitos

| O quê | Versão |
|---|---|
| JDK | **25** (o `pom.xml` usa `maven.compiler.release=25`; o `JAVA_HOME` precisa apontar para ele) |
| PostgreSQL | banco `topicos2db`, usuário `postgres` |
| Docker Desktop | para o Keycloak 26.4, o Mailpit, o SeaweedFS e o RabbitMQ (`docker-compose.yml`), e para os testes (Dev Services) |

## Como subir

0. **Variáveis de ambiente:** copie o modelo para `.env` na raiz do projeto
   (`cp .env.example .env`; no Windows, `copy .env.example .env`) e troque `DB_PASSWORD` pela senha do seu
   PostgreSQL. O `.env` está no `.gitignore` e é lido pelo Quarkus e pelo `docker compose`; sem ele nenhum
   dos dois sobe. Cada variável está comentada no `.env.example`. Quem já tinha um `.env` precisa copiar dele `FRONTEND_URL` e `AUTH_COOKIE_SECURE` (no
   dev há valores padrão), o bloco **S3** (`S3_ENDPOINT`, `S3_REGION`, `S3_BUCKET`, `S3_ACCESS_KEY`, `S3_SECRET_KEY`) e os blocos
   **RabbitMQ** (`RABBITMQ_*`) e **e-mail** (`MAILER_*`); sem eles o dev usa os valores do modelo.
1. **PostgreSQL** rodando, com o banco criado (`create database topicos2db;`).
2. **Keycloak, Mailpit, SeaweedFS e RabbitMQ:** `docker compose up -d`. Keycloak em <http://localhost:8180> (com o tema
   do FinControl), Mailpit em <http://localhost:8025> (caixa dos e-mails de "Esqueci minha senha" e das notificações),
   SeaweedFS com a API S3 em `127.0.0.1:8333` e os arquivos em <http://127.0.0.1:8888/buckets/fincontrol/> e
   RabbitMQ em `localhost:5672` com o painel em <http://localhost:15672> (veja [Mensageria](#mensageria-rabbitmq)).
   Detalhes em [KEYCLOAK.md](KEYCLOAK.md). Quem já tinha o Keycloak rodando de uma versão anterior precisa
   recriá-lo uma vez (`docker compose down` e `docker compose up -d`) para importar o realm novo.
3. **Back:** `./mvnw quarkus:dev` (no Windows, `.\mvnw.cmd quarkus:dev`). API em <http://localhost:8080> e
   Swagger em <http://localhost:8080/q/swagger-ui> (para chamar rotas protegidas, cole em **Authorize** o token de
   `POST /auth/login`).
4. **Front:** veja o README do `fincontrol-frontend`.

## Dados de demonstração

O banco usa `drop-and-create`: **a cada subida do back ele é recriado** e carregado com:

- `referencia.sql`: os 27 estados, os 5.571 municípios da lista oficial do IBGE (gerada uma vez, ligada pelo
  código IBGE) e as faixas de CEP de cada UF;
- `import.sql`: usuários, planos, cupons, assinaturas, pagamentos de 2025 a out/2026, histórico de mudanças
  de assinatura, eventos de auditoria, base de CEPs de clientes, log de consultas de CEP e execuções da cobrança,
  e a área do cliente pensada para a demonstração de **12/12/2026**: o João tem seis meses de transações
  (jul a 11/12/2026) em sete categorias, metas de novembro e dezembro (Alimentação em alerta, Lazer estourada,
  Transporte e Saúde dentro do limite), quatro recorrências (Salário dia 5, Aluguel dia 10, Academia dia 12 e
  Internet dia 15; a Academia fica pendente para o botão "Gerar lançamentos pendentes" em 12/12) e seis
  notificações (três não lidas). O Diego (Gratuito) tem uma categoria e poucas transações, para mostrar os
  bloqueios do plano.

Para voltar ao estado inicial, basta reiniciar o back. Para zerar também o Keycloak (contas criadas nos testes):
`docker compose down` e `docker compose up -d`.

O login é feito pela API (`POST /auth/login`), que consulta o Keycloak: o front não fala com ele e a senha não é
gravada no banco. Detalhes em [KEYCLOAK.md](KEYCLOAK.md).

Usuários (senha = primeiro nome em minúsculas + `12345`, ex.: `carla12345`):

| E-mail | Papel | Situação |
|---|---|---|
| `admin@fincontrol.com` (`admin12345`) | ADMIN | ativo |
| `beatriz@fincontrol.com` | ADMIN | ativo |
| `joao@email.com` | USER | Empreendedor anual (MEI): usuário da demonstração da área do cliente |
| `carla@email.com` | USER | Essencial mensal (pagamento de 10/10 estornado) |
| `bruno@email.com` | USER | Empreendedor, downgrade agendado |
| `fernanda@email.com` | USER | Essencial anual, cancelamento agendado |
| `luana@email.com` | USER | Essencial com cupom BLACKFRIDAY |
| `marcos@email.com` | USER | Empreendedor **pendente**: 2 de 3 cobranças recusadas (simulação ligada) |
| `diego@email.com`, `patricia@email.com` | USER | Gratuito, cadastro simples (incompleto); o Diego mostra os bloqueios do plano |
| `ana@email.com`, `rafael@email.com` | USER | **desativados** (Rafael ainda com plano pago) |

## Área administrativa

| Função | Endpoints |
|---|---|
| Painel (MRR, receita, receita em risco, assinantes, conversão) | `GET /admin/dashboard` |
| Auditoria (somente leitura) | `GET /admin/auditoria`, `/filtros`, `/{id}` |
| Usuários: filtros, CSV, linha do tempo, encerrar sessões | `GET /admin/usuarios`, `/exportacao`, `/{id}/linha-do-tempo`, `POST /{id}/sessoes/encerramento` |
| Cobrança: disparo manual ("cobrar até" uma data) e histórico | `POST /admin/cobrancas/processar?data=`, `GET /execucoes`, `/resumo`, `/dias-sem-execucao` |
| Pagamentos: lista com filtros, totais e estorno | `GET /admin/pagamentos`, `/resumo`, `POST /{id}/estorno` |
| Simulação de recusa da cobrança (sem gateway) | `PATCH /admin/usuarios/{id}/assinatura/simulacao-recusa` |
| Cupons: limite de usos, planos e métricas | `GET/POST/PUT /cupons` (`limiteUsos`, `idPlanos`, `usos`, `descontoConcedido`) |
| Imagem do plano: enviar/trocar e remover | `PUT /planos/{id}/imagem` (multipart, parte `arquivo`), `DELETE /planos/{id}/imagem` |
| Imagem do plano: exibir e baixar (público) | `GET /planos/{id}/imagem?v={versao}` (`&download=true` para baixar) |
| Catálogo de planos (USER e ADMIN) | `GET /planos/catalogo` |
| Base de CEPs de clientes | `GET/PUT /admin/ceps`, `/verificacao`, `/revalidacao`, `/importacao`, `/configuracao`, `/consultas` |
| Endereço do cadastro de cliente (público) | `GET /enderecos-cliente/cep/{cep}`, `/municipios`, `/sugestoes` |

Pagamento simulado (RN15): com a simulação de recusa ligada, a cobrança grava o pagamento como recusado, a
assinatura fica **pendente** com o plano atual e o período parado, e a cobrança seguinte tenta de novo; na 3ª
recusa seguida volta ao Gratuito. Cada tentativa vai para o histórico da assinatura e para a linha do tempo.
O **estorno** só mexe no registro financeiro: a receita do mês do estorno diminui, a assinatura não muda.
Cancelar uma assinatura pendente volta ao Gratuito na hora; a troca de plano fica bloqueada até a cobrança passar.

**Cupons**: `limiteUsos` nulo = sem limite e nenhum plano marcado = todos (os cupons antigos continuam assim).
Uso = adesão: a assinatura com o cupom vigente, agendado ou já pago com ele; desfazer um agendamento libera o
uso. As regras valem na troca de plano e na simulação. O desconto de cada cobrança fica gravado no pagamento
(`valorDesconto`), e as métricas somam só os pagamentos aprovados.

Toda listagem é paginada: o corpo traz o `PageResponse` e a resposta repete a paginação nos headers
`X-Page`, `X-Page-Size` e `X-Total-Count`. As fórmulas dos indicadores estão no Swagger.

### Privacidade

- O admin **nunca** vê o conteúdo das finanças pessoais (transações, categorias e contatos), nem valores,
  nomes, somas ou médias: só quantidades.
- Assinatura, pagamento, plano e cupom (a relação do usuário com o FinControl) são visíveis ao admin.
- CPF/CNPJ e telefone não aparecem na exportação, na auditoria (só "alterado", sem valores) nem na linha do tempo.

### Endereço dos clientes

O cadastro completo de cliente (auto-registro e formulário do admin) usa uma **base própria de CEPs**:
base local → ViaCEP (opcional, timeout curto) → modo manual (UF pela faixa do CEP, município da lista do IBGE).
O back valida o endereço antes de criar a conta no Keycloak. Os **contatos** continuam com `GET /cep/{cep}`
e nunca entram na base.

## Imagens dos planos (Object Storage S3)

Trabalho 5: upload, armazenamento, exibição, download e exclusão de arquivos num Object Storage compatível com
a API S3. No FinControl, os "produtos" são os **planos**: cada plano tem **uma imagem**, enviada pelo admin e
exibida no **catálogo de planos** do usuário (front-end).

**Por que SeaweedFS:** é open source (Apache 2.0), roda num único container (`weed mini`: master, volume, filer e
S3 num processo), tem um navegador de arquivos (filer) para mostrar o que foi gravado e é compatível com a API S3,
então o back usa o cliente S3 padrão da AWS (`quarkus-amazon-s3`) e poderia trocar para a AWS só mudando o `.env`.

**Regras:**

- **Validação:** JPEG, PNG ou WebP, até **2 MB** (2 097 152 bytes). O tipo vem do **conteúdo** do arquivo
  (magic bytes), nunca da extensão nem do `Content-Type`: um `.txt` renomeado para `.png` é recusado, e um JPEG
  enviado como `.png` é gravado como `.jpg`. Erros respondem 400 no campo `arquivo`; corpo acima de 3 MB
  recebe 413.
- **Chave no bucket:** `planos/{id}/{uuid}.{ext}`. Cada envio gera uma chave nova; a chave nunca sai da API (o
  front recebe só a `versao`, que é o uuid).
- **Troca:** o objeto novo é enviado, os metadados são gravados (com lock no plano) e só **depois do commit** o
  objeto antigo é apagado. Se a gravação falhar, o objeto novo é apagado.
- **Remoção da imagem:** apaga os metadados e, depois do commit, o objeto. Plano sem imagem: 204, nada muda.
- **Exclusão do plano:** segue as regras de sempre (plano com assinaturas, pagamentos ou cupons não sai); quando
  sai, a imagem é apagada do bucket. Exclusão barrada não apaga nada.
- **Desativar o plano** mantém a imagem; ele só sai do catálogo. A imagem de plano inativo continua pública
  (é conteúdo do catálogo, não dado pessoal).
- **Auditoria:** "Envio de imagem do plano" e "Remoção de imagem do plano", com o antes e depois (nome, tamanho
  e data de envio).
- **Armazenamento fora do ar:** o back sobe mesmo assim (só avisa no log); enviar ou ler uma imagem responde 503
  até o SeaweedFS voltar, sem mudar o banco.

**Leitura, cache e download:** `GET /planos/{id}/imagem` é público (o `<img>` do front não leva token) e o back
lê o objeto no S3. Com `?v=` da versão atual a resposta fica em cache por 1 ano (`immutable`); sem ela, o
navegador revalida com `If-None-Match` e recebe 304 (respondido só com o banco, sem ler o S3). `download=true`
responde com `Content-Disposition: attachment`.

**Arquivos órfãos:** o banco é recriado a cada subida do back (`drop-and-create`), mas o SeaweedFS guarda os
arquivos num volume. Depois de reiniciar o back, os planos voltam sem imagem e os objetos antigos ficam no bucket
sem uso (as chaves são uuids, então nunca colidem). Para zerar só o armazenamento:
`docker compose rm -sf seaweedfs && docker volume rm fincontrol-backend_seaweedfs-data && docker compose up -d`.

**Credenciais e portas:** as credenciais do `.env` só valem na **primeira** subida do SeaweedFS (ficam no volume);
para trocá-las, zere o volume como acima. As portas 8333 e 8888 ficam só em `127.0.0.1`, porque o filer não tem
autenticação.

## Área do cliente

Endpoints do `USER` (todos com `@RolesAllowed("USER")`, sempre do usuário logado; id de outro usuário responde 404,
RN12). Enums saem como `{ "id", "nome" }` e entram como `idXxx`.

| Função | Endpoints |
|---|---|
| Painel do mês (RN01, RN03, RN04) | `GET /meu-painel?mes=AAAA-MM` (padrão: mês atual) |
| Metas de gastos por categoria (RN02) | `GET /metas?mes=`, `GET/PUT/DELETE /metas/{id}`, `POST /metas`, `POST /metas/copia?de=&para=` |
| Recorrências | `GET /recorrencias`, `GET/PUT/DELETE /recorrencias/{id}`, `POST /recorrencias`, `POST /recorrencias/geracao` |
| Simulador de IRPF (RN10) | `POST /irpf/simulacao` |
| Uso do plano (RN17) | `GET /meu-plano/recursos` |
| Minha assinatura e checkout | `GET /minha-assinatura`, `GET /minha-assinatura/cupons/{codigo}?idPlano=`, `POST /minha-assinatura/troca/simulacao`, `POST/DELETE /minha-assinatura/troca`, `POST /minha-assinatura/cancelamento`, `GET /minha-assinatura/pagamentos` |
| Notificações | `GET /notificacoes?somenteNaoLidas=`, `GET /notificacoes/nao-lidas`, `PATCH /notificacoes/{id}/leitura`, `PATCH /notificacoes/leitura` |

- **Painel:** saldo = receitas − despesas (RN01); projeção das despesas = (despesas até hoje ÷ dia de hoje) × dias do
  mês, só no mês atual e nunca abaixo do já lançado (mês passado: as despesas do mês; futuro: 0) (RN03); variação %
  por categoria contra o mês anterior, `null` quando o anterior foi zero (RN04); evolução de 6 meses; metas do mês;
  as 5 últimas transações do mês.
- **Metas (RN02):** uma por categoria de **despesa** e mês. Semáforo: dentro do limite, **alerta** a partir de 80% e
  **estourada** a partir de 100%. Uma despesa que faz a meta mudar de faixa publica `meta.alerta` ou
  `meta.estourada` (notificação e e-mail). Excluir a categoria exclui as metas dela.
- **Recorrências:** uma transação por mês no dia escolhido (dia 31 vira o último dia dos meses curtos), dentro de
  início e fim. A geração é idempotente: começa no mês seguinte ao da última gerada (`ultimaGeracao`). Roda todo dia
  às 03:30 (`fincontrol.recorrencia.cron`) para todos e pelo botão "Gerar lançamentos pendentes"
  (`{ "geradas": n }`). As transações geradas têm `idRecorrencia`; excluir a recorrência mantém as transações.
  Uma categoria usada por recorrências não pode ser excluída.
- **Limites do plano (RN17):** valem os do plano da assinatura **ativa ou pendente** (o vigente; a troca agendada só
  vale na próxima cobrança). Passar do limite de transações ou de metas **do mês** responde 400 no campo `plano`
  ("Seu plano permite até N transações por mês..."); recorrências e o simulador de IRPF fora do plano respondem
  **403** com o motivo no `detail`.
- **Minha assinatura:** o checkout usa o mesmo `AssinaturaService` da área administrativa (RN16, pagamento simulado
  RN15). A resposta não traz a observação interna do admin nem a simulação de recusa. O histórico da assinatura
  registra a origem **Usuário** e a auditoria registra o próprio cliente como autor (`papelAutor` = Usuário).
  O cupom digitado é conferido em `/cupons/{codigo}`: 400 no campo `codigoCupom` ("Cupom inválido, expirado ou
  esgotado." ou "Este cupom não vale para o plano escolhido.").
- **IRPF (RN10):** base = renda − dependentes × `DEDUCAO_DEPENDENTE_IRPF` (parâmetro fiscal vigente) − outras
  deduções; tabela = faixas com a maior `vigenciaInicio` até hoje; `usarReceitasDoMes` usa a soma das receitas do
  mês como renda. O imposto anual é uma estimativa simples (mensal × 12).

## Mensageria (RabbitMQ)

Os eventos de domínio saem do back pelo **RabbitMQ** (extensão `quarkus-messaging-rabbitmq`) e viram notificações
no app e e-mails.

```
service --Event<EventoDominio>--> PublicadorEventos --(depois do commit)--> exchange fincontrol.eventos (topic)
    --routing key "#"--> fila fincontrol.notificacoes --> NotificacaoConsumer --> Notificacao + e-mail (Mailpit)
```

- **Publicação:** os services disparam um evento CDI; o `PublicadorEventos` observa com
  `@Observes(during = TransactionPhase.AFTER_SUCCESS)` e envia pelo canal `eventos-out`. Transação desfeita não
  publica nada. Com o RabbitMQ fora do ar o app continua funcionando: a falha só vai para o log.
- **Exchange** `fincontrol.eventos` (topic, durável). A **routing key** é o tipo do evento em minúsculas com ponto.
- **Fila** `fincontrol.notificacoes` (durável, ligada com `#`): o `NotificacaoConsumer` grava a `Notificacao` e,
  nos tipos com e-mail, envia pelo `quarkus-mailer` para o Mailpit (SMTP `localhost:1025`). Uma mensagem que o
  consumidor não consegue processar vai para a fila `fincontrol.notificacoes.dlq` (dead letter, exchange
  `fincontrol.eventos.dlx`).
- **Corpo** (JSON): `{ "tipo", "idUsuario", "titulo", "mensagem", "link", "ocorridoEm" }`.

| Id | Tipo | Routing key | E-mail | Quando |
|---|---|---|---|---|
| 1 | Boas-vindas | `boas.vindas` | sim | cadastro simples ou completo de um USER |
| 2 | Transação lançada | `transacao.criada` | não | nova transação ("Despesa de R$ X lançada em Categoria.") |
| 3 | Meta em alerta | `meta.alerta` | sim | despesa fez a meta passar de 80% |
| 4 | Meta estourada | `meta.estourada` | sim | despesa fez a meta passar de 100% |
| 5 | Pagamento aprovado | `pagamento.aprovado` | sim | troca de plano cobrada na hora e cobrança do agendador |
| 6 | Pagamento recusado | `pagamento.recusado` | sim | cobrança recusada (simulação de recusa) |
| 7 | Pagamento estornado | `pagamento.estornado` | sim | estorno feito pelo admin |
| 8 | Assinatura alterada | `assinatura.alterada` | sim | troca feita ou agendada, troca desfeita, cancelamento, volta ao Gratuito |
| 9 | Recorrência gerada | `recorrencia.gerada` | não | lançamentos gerados pelas recorrências |

**Ver funcionando:**

1. `docker compose up -d` e `./mvnw quarkus:dev`. Na subida o back declara o exchange, a fila e a dead letter.
2. Painel do RabbitMQ: <http://localhost:15672> (usuário e senha `RABBITMQ_USER`/`RABBITMQ_PASSWORD` do `.env`;
   no modelo, `fincontrol`/`fincontrol-dev-secret`). Em **Exchanges › fincontrol.eventos** aparece o gráfico de
   mensagens publicadas e a ligação com a fila; em **Queues › fincontrol.notificacoes**, as entregas e o consumidor.
   Para ver uma mensagem parada na fila, pare o back, lance algo pelo front e use **Get messages** na fila (com o
   back de volta, o consumidor processa o que ficou).
3. Entre como `joao@email.com` e lance uma despesa de R$ 150,00 em **Transporte** (dezembro): ela gera
   `transacao.criada` e, como a meta de Transporte passa de 80% (R$ 330,00 de R$ 400,00), `meta.alerta`. O sino do front mostra as duas
   notificações e o e-mail do alerta chega no Mailpit (<http://localhost:8025>).
4. Trocar de plano em **Minha assinatura** gera `assinatura.alterada` e `pagamento.aprovado` (com e-mail).

`MAILER_MOCK=true` no `.env` não envia o e-mail: só escreve no log (útil sem o Mailpit). Nos testes os canais são
em memória (`smallrye-in-memory`) e o mailer é simulado (`MockMailbox`).

## Configurações

| Propriedade | Padrão | Para quê |
|---|---|---|
| `quarkus.s3.endpoint-override` | `S3_ENDPOINT` | endereço da API S3 (SeaweedFS: `http://localhost:8333`) |
| `fincontrol.storage.bucket` | `S3_BUCKET` | bucket das imagens (criado na subida se faltar) |
| `quarkus.s3.aws.credentials.static-provider.*` | `S3_ACCESS_KEY`, `S3_SECRET_KEY` | credenciais do S3 |
| `quarkus.http.limits.max-body-size` | `3M` | limite do corpo da requisição (a imagem tem até 2 MB) |
| `fincontrol.cep.api-externa.habilitada` | `true` | valor inicial da consulta ao ViaCEP (o admin liga e desliga na tela, sem reiniciar) |
| `fincontrol.cobranca.cron` | `0 0 3 * * ?` | horário da cobrança automática |
| `fincontrol.recorrencia.cron` | `0 30 3 * * ?` | horário da geração diária das recorrências (`RECORRENCIA_CRON`) |
| `rabbitmq-host`, `rabbitmq-port` | `RABBITMQ_HOST`, `RABBITMQ_PORT` (`localhost`, `5672`) | RabbitMQ da mensageria |
| `rabbitmq-username`, `rabbitmq-password` | `RABBITMQ_USER`, `RABBITMQ_PASSWORD` | credenciais do RabbitMQ (no dev, padrão `fincontrol`/`fincontrol-dev-secret`) |
| `quarkus.mailer.host`, `.port`, `.from` | `MAILER_HOST`, `MAILER_PORT`, `MAILER_FROM` (`localhost`, `1025`, `nao-responda@fincontrol.com`) | SMTP dos e-mails das notificações (Mailpit) |
| `quarkus.mailer.mock` | `MAILER_MOCK` (`false`) | `true` só escreve o e-mail no log |

## Testes

```shell
./mvnw test
```

299 testes (JUnit 5). Os unitários (sem banco) cobrem códigos dos enums, indicadores do painel, auditoria,
regras de CEP, cobrança, acesso, exportação CSV, as regras das imagens e as regras da área do cliente (painel,
metas, recorrências, IRPF, limites do plano, cupom do cliente e textos dos eventos). Os de integração
(`@QuarkusTest`) cobrem login, controle de acesso (401 e 403), as imagens dos planos, o catálogo e os endpoints da
área do cliente (inclusive RN12 e os bloqueios por plano) com um **PostgreSQL descartável do Dev Services**
(Testcontainers), o S3 simulado (`@InjectMock ArmazenamentoService`), os canais de mensageria em memória e o
mailer simulado: **o Docker precisa estar rodando** para o `./mvnw test` (o RabbitMQ e o Mailpit não).

## Deploy em nuvem (custo zero)

| Peça | Onde | Como |
|---|---|---|
| API (Quarkus) | Render, plano Free | `Dockerfile` da raiz (compila com a imagem oficial do Maven e roda no JRE 25, heap limitado para 512 MB) |
| Keycloak | Render, plano Free | `deploy/keycloak/Dockerfile`: importa `keycloak/fincontrol-realm.json` e o tema na primeira subida |
| PostgreSQL | Neon | dois bancos no mesmo projeto: um da API e um do Keycloak, cada um com o seu usuário |
| Imagens dos planos (S3) | Supabase Storage | API compatível com S3 (`S3_ENDPOINT=https://<projeto>.storage.supabase.co/storage/v1/s3`) |
| RabbitMQ | CloudAMQP, plano Little Lemur | AMQPS na porta 5671 (`RABBITMQ_SSL=true` e `RABBITMQ_VIRTUAL_HOST`) |
| Front | Cloudflare Pages | veja o README do front: o `/api` do Pages repassa para a API, então front e API ficam no mesmo site e o cookie `SameSite=Strict` funciona |

- O realm lê do ambiente `KEYCLOAK_CLIENT_SECRET`, `FRONTEND_URL`, `KC_SSL_REQUIRED`, `KC_SMTP_HOST` e `KC_SMTP_PORT`
  (com os valores de desenvolvimento como padrão, então o `docker compose` continua igual).
- Primeira subida da API com `DB_GENERATION=drop-and-create` e `DB_LOAD_SCRIPT=referencia.sql,import.sql` para criar o
  banco com os dados de demonstração; depois troque para `none` e `no-file`, senão cada reinício apaga o banco.
- Sem servidor de e-mail na nuvem: `QUARKUS_MAILER_MOCK=true` (as notificações continuam aparecendo no sino).
- O plano Free do Render dorme depois de 15 minutos sem acesso e leva cerca de 1 minuto para acordar. O
  `deploy/keepalive/worker.js` (Cloudflare Worker com cron `*/10 * * * *`) pinga a API e o Keycloak das 07h às 23h
  de Brasília até a data da variável `ATE`. A janela existe porque as 750 horas gratuitas do mês valem para o
  workspace inteiro do Render: dois serviços acordados 24 horas por dia gastariam tudo. Abrir a URL do worker acorda os
  dois na hora.
