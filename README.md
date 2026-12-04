# DoriSnooze

Despertador Android **100% gratuito** que obriga a cumprir uma tarefa antes de conseguires desligar o alarme — para acabar de vez com o hábito de carregar no soneca para sempre.

Já existem várias apps parecidas (Alarmy, Sleep If U Can, I Can't Wake Up!, etc.), mas todas escondem a maior parte das tarefas atrás de anúncios ou de uma subscrição. O DoriSnooze não tem anúncios nem compras dentro da app.

## Como funciona

Quando o alarme toca, abre-se um ecrã a tela cheia por cima do ecrã de bloqueio. O som só para de vez depois de completares as tarefas que escolheste ao criar esse alarme. Enquanto o alarme toca, os botões de volume e de recuar ficam bloqueados, e se tentares sair da app (por exemplo com o botão "Home"), ela volta a abrir-se sozinha.

Há um botão de soneca opcional e limitado: configurável entre 0 (desativado) e 20 minutos por alarme, até um máximo de 3 vezes. Depois de esgotares as 3 sonecas, o botão desaparece e só resta mesmo cumprir as tarefas.

## Tarefas disponíveis

- **Matemática** — resolver uma conta, com dificuldade ajustável
- **Jogo da memória** — repetir uma sequência de cores (estilo Simon)
- **Abanar o telemóvel** — abanar um número de vezes à escolha
- **Escrever uma frase** — copiar uma frase à letra
- **Scan de código** — ir fisicamente a outra divisão scanear um código de barras/QR escolhido antecipadamente
- **Foto de um local** — tirar uma foto de um sítio específico (prova visual, sem verificação automática)
- **Exercício físico** — agachamentos, flexões ou abdominais, contados automaticamente pela câmara com deteção de pose (ML Kit)
- **Caça aos objetos** — apontar a câmara a objetos físicos à tua escolha, de uma lista de 40, até encontrares os suficientes (reconhecimento de imagem, ML Kit)

Podes combinar várias tarefas no mesmo alarme, encadeadas uma a seguir à outra.

Houve uma tarefa de "fazer a cama" (foto da cama feita) que foi removida: não há forma fiável de verificar automaticamente que a cama está mesmo feita, e manter uma tarefa que não prova nada não fazia sentido.

## Estado atual

Em testes pessoais. A tarefa de foto de um local é "de honra" — tira e mostra a foto, mas não há verificação automática de que é o sítio certo. A tarefa de caça aos objetos usa um modelo genérico em inglês; alguns objetos da lista podem precisar de afinação depois de testados na prática.

## Stack técnica

- Kotlin + Jetpack Compose
- Room (persistência dos alarmes)
- AlarmManager (alarmes exatos, sobrevivem a reboot)
- CameraX + ML Kit (deteção de código de barras/QR, deteção de pose, reconhecimento de imagem)
- minSdk 26, compileSdk/targetSdk 35

## Compilar

Abre a pasta do projeto no Android Studio e deixa sincronizar o Gradle — não é preciso mais nenhuma configuração manual. Para gerar um APK de release assinado, cria um `local.properties` com as propriedades `RELEASE_STORE_FILE`, `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS` e `RELEASE_KEY_PASSWORD` apontando para a tua própria keystore.
