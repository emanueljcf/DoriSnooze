# Estado e próximos passos

Última atualização: 2026-12-22. Ler primeiro ao retomar; atualizar no fim de cada sessão.

## Onde estamos

- A app compila e corre num telemóvel real.
- Último commit: `53ffb70` (2026-12-05), quatro correções vindas do teste real:
  volume do alarme a começar mais alto, fixação do ecrã enquanto toca, botão
  para trocar de tarefa ao fim de 30 s, e a caça ao objeto refeita (um objeto
  de cada vez, com confirmação em 3 frames).
- Oito tarefas: matemática, memória, abanar, escrever uma frase, ler um QR,
  foto do sítio, foto da cama feita e exercício com contagem pela câmara.

## Limites conhecidos

- As fotos do sítio e da cama são por confiança, sem reconhecimento de imagem.
- Sem administração do dispositivo, não dá para impedir desinstalar a app
  enquanto toca; a fixação do ecrã é o que há.
- Os scripts `gradlew`/`gradlew.bat` não estão no repositório (só a
  configuração do wrapper); compila-se com uma instalação do Gradle 8.9.

## Próximos passos

1. O dono testa a versão nova no telemóvel e reporta.
