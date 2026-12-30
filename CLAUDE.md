# Instruções para o Claude neste projeto

## Testes mockados ao finalizar uma lógica

Sempre que considerarmos uma lógica do backend finalizada (service, regra de negócio, mapper, componente, correção ou refatoração), pergunte antes de encerrar se devemos usar a skill `testes-mockados` para criar os testes unitários mockados dessa lógica.

- Faça a pergunta uma vez, ao final, em uma frase curta.
- Se o usuário aceitar, use a skill `testes-mockados`.
- Se recusar, siga sem criar testes.
- Não pergunte por alterações só de frontend, documentação ou configuração.
