# 🍔 App de Delivery para Restaurantes

Desafio proposto pelo Professor **Alessandro Paz** na aula de **Desenvolvimento de Despositivos Móveis** na **Universidade Santa Cecília**.

Aplicativo Android simples de delivery, desenvolvido em **Kotlin** com **Jetpack Compose**, que usa **Firebase Authentication** para login e **Cloud Firestore** para armazenar os dados.
Restaurantes cadastram itens no cardápio e atualizam o status dos pedidos. Clientes escolhem um restaurante, montam o pedido e acompanham o andamento.

---

## 📋 Requisitos do desafio atendidos

| Código | Descrição | Como foi atendido |
|---|---|---|
| **RN01** | Usuário é "Cliente" ou "Restaurante", com funcionalidades específicas | Campo `role` salvo em `users/{uid}`. A interface muda conforme o perfil, e as **regras do Firestore** bloqueiam no servidor quem não tem permissão (só restaurante cria itens, só cliente cria pedidos). |
| **RF01** | Login e criação de conta com Firebase Auth | Tela de login/cadastro com e-mail e senha. |
| **RF02** | Cliente faz pedidos escolhendo itens do menu | Cliente escolhe o restaurante, define as quantidades com **+ / −** e confirma. |
| **RF03** | Firestore armazena os detalhes do pedido, incluindo quem pediu | Coleção `orders` com `clientId`, `clientName`, itens, total, status e data. |

## ✨ Funcionalidades

**Cliente**
- Criar conta e fazer login
- Listar restaurantes cadastrados
- Ver o cardápio e montar o carrinho
- Finalizar o pedido
- Acompanhar o status dos próprios pedidos

**Restaurante**
- Criar conta e fazer login
- Criar itens do cardápio (nome, descrição e preço)
- Ver os pedidos recebidos
- Atualizar o status: `EM_PREPARO`, `SAIU_PARA_ENTREGA`, `ENTREGUE`

## 🛠️ Tecnologias

- Kotlin
- Jetpack Compose
- Firebase Authentication (e-mail e senha)
- Cloud Firestore
- Kotlin Coroutines

---

## 📁 Estrutura do projeto

```
app/src/main/java/com/exemplo/delivery/
├── Models.kt         # Classes de dados: AppUser, Product, OrderItem, Order
├── Repo.kt           # Acesso ao Firebase Auth e Firestore
└── MainActivity.kt   # Telas (login, cliente, restaurante) em Compose
```

> Se o seu pacote tiver outro nome, o caminho acima muda, mas os arquivos são os mesmos.

## 🗄️ Estrutura do banco (Firestore)

| Coleção | Campos |
|---|---|
| `users/{uid}` | `uid`, `name`, `email`, `role` (`CLIENTE` ou `RESTAURANTE`) |
| `products/{id}` | `id`, `restaurantId`, `name`, `description`, `price` |
| `orders/{id}` | `id`, `clientId`, `clientName`, `restaurantId`, `restaurantName`, `items[]`, `total`, `status`, `createdAt` |

As coleções são criadas automaticamente no primeiro registro salvo.

---

# 🚀 Como rodar o projeto

## O que você precisa antes

- [Android Studio](https://developer.android.com/studio) (versão recente)
- Uma conta Google (para usar o Firebase)
- Um celular Android (7.0 / API 24 ou superior) **ou** um emulador
- Conexão com a internet

## Passo 1: Clonar o repositório

```bash
git clone https://github.com/SEU_USUARIO/AppDeliveryDesafio.git
```

No Android Studio: **File → Open** e selecione a pasta do projeto. Aguarde o Gradle sincronizar.

## Passo 2: Criar o projeto no Firebase

1. Acesse o [Console do Firebase](https://console.firebase.google.com) e clique em **Adicionar projeto**.
2. Dê um nome (ex.: `delivery-app`). O Google Analytics pode ficar desativado.

## Passo 3: Registrar o app Android

1. Na tela inicial do projeto Firebase, clique no ícone do **Android**.
2. Em **Nome do pacote**, informe o `applicationId` do projeto. Para descobrir, abra `app/build.gradle.kts` e procure por `applicationId`.
   > ⚠️ O nome precisa ser **idêntico**, senão o Firebase não reconhece o app.
3. O SHA-1 **não é necessário** para login com e-mail e senha.
4. Baixe o arquivo **`google-services.json`**.

## Passo 4: Colocar o `google-services.json` no projeto

1. No Android Studio, mude a visualização do painel esquerdo de **Android** para **Project**.
2. Cole o arquivo dentro da pasta **`app/`** (no mesmo nível do `build.gradle.kts` do módulo).

```
Delivery/
└── app/
    ├── google-services.json   ← aqui
    └── build.gradle.kts
```

> 🔒 Este arquivo pode não estar no repositório (veja a seção de segurança abaixo). Cada pessoa que for rodar o projeto precisa gerar o seu próprio no Firebase.

## Passo 5: Ativar a autenticação

1. No console, vá em **Build → Authentication → Vamos começar**.
2. Na aba **Sign-in method**, ative **E-mail/senha**.

## Passo 6: Criar o banco Firestore

1. Vá em **Build → Firestore Database → Criar banco de dados**.
2. Escolha uma região (ex.: `southamerica-east1`, São Paulo).
3. Inicie em **modo de produção**.

## Passo 7: Publicar as regras de segurança

Na aba **Regras** do Firestore, substitua o conteúdo pelo abaixo e clique em **Publicar**:

```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {

    function logado() { return request.auth != null; }
    function roleDe(uid) {
      return get(/databases/$(database)/documents/users/$(uid)).data.role;
    }

    match /users/{uid} {
      allow read: if logado();
      allow create, update: if logado() && request.auth.uid == uid;
    }

    // Somente restaurantes criam itens (RN01)
    match /products/{id} {
      allow read: if logado();
      allow create: if logado()
        && request.resource.data.restaurantId == request.auth.uid
        && roleDe(request.auth.uid) == 'RESTAURANTE';
      allow update, delete: if logado() && resource.data.restaurantId == request.auth.uid;
    }

    // Somente clientes criam pedidos (RN01)
    match /orders/{id} {
      allow create: if logado()
        && request.resource.data.clientId == request.auth.uid
        && roleDe(request.auth.uid) == 'CLIENTE';
      allow read: if logado()
        && (resource.data.clientId == request.auth.uid
            || resource.data.restaurantId == request.auth.uid);
      allow update: if logado() && resource.data.restaurantId == request.auth.uid;
    }
  }
}
```

## Passo 8: Rodar o app

### Opção A: Celular físico (recomendado)

1. No celular, vá em **Configurações → Sobre o telefone** e toque **7 vezes** em **Número da versão**.
2. Em **Opções do desenvolvedor**, ative a **Depuração USB**.
3. Conecte o cabo USB (precisa ser um cabo que transfira dados) e toque em **Permitir** quando o celular perguntar.
4. No Android Studio, escolha o aparelho no seletor de dispositivos no topo.
5. Clique em **Run ▶** (ou **Shift + F10**).

### Opção B: Emulador

1. Abra **Tools → Device Manager → Create Device**.
2. Escolha um Pixel com imagem do sistema **API 34** ou superior (x86_64).
3. Inicie o emulador, **espere chegar na tela inicial** e então clique em **Run ▶**.

---

# 🧪 Como testar o fluxo completo

1. **Crie uma conta de Restaurante:** na tela inicial, toque em *Não tem conta? Cadastre-se*, preencha os dados e marque **Restaurante**.
2. Na aba **Cardápio**, adicione 2 ou 3 itens (nome, descrição e preço, ex.: `25.90`).
3. Toque em **Sair**.
4. **Crie uma conta de Cliente** (marque **Cliente**).
5. Na aba **Restaurantes**, escolha o restaurante criado.
6. Use o **+** para adicionar itens e toque em **Fazer pedido**.
7. No Firebase Console, abra **Firestore Database** e confira a coleção `orders`. O documento mostra quem pediu (`clientId` e `clientName`), os itens e o total. ✅ (RF03)
8. Entre novamente como **Restaurante**, abra a aba **Pedidos** e altere o status.
9. Entre como **Cliente**, abra **Meus pedidos** e toque em **Atualizar** para ver o novo status.

---

# 🧯 Problemas comuns

| Problema | Solução |
|---|---|
| `google-services.json is missing` | O arquivo precisa estar em `app/`, e não na raiz do projeto. |
| `No matching client found for package name` | O `applicationId` do app é diferente do pacote cadastrado no Firebase. |
| `PERMISSION_DENIED` | As regras do Firestore não foram publicadas, ou o documento do usuário em `users` não existe. |
| Erro de senha ao cadastrar | O Firebase exige no mínimo **6 caracteres**. |
| `Can't find service: package` ao instalar | O emulador não terminou de iniciar. Aguarde a tela inicial ou use **Cold Boot Now** no Device Manager. |
| Celular não aparece no Android Studio | Troque o cabo ou a porta, confira a Depuração USB e rode `adb devices` no terminal. |
| Nenhum restaurante aparece para o cliente | Crie antes uma conta de Restaurante e adicione itens ao cardápio. |
| App sem resposta ao entrar | Verifique a conexão com a internet do aparelho. |

---

## 👨‍💻 Autor

Desenvolvido por **Guilherme Silva**
