---
name: testes-mockados
description: Cria testes unitários mockados (JUnit 5 + Mockito + AssertJ, sem banco e sem contexto Spring) para uma lógica do backend Java deste projeto Football League API. Use sempre que uma lógica de service, component, mapper ou repository for considerada finalizada, quando o usuário pedir testes unitários, teste de service, teste com mock, cobertura de regra de negócio, ou disser que terminou uma feature, correção ou refatoração no backend e quiser testá-la, mesmo sem citar a palavra "mock".
---

# Testes mockados do backend

Cria testes unitários com mocks para a lógica que acabou de ser escrita ou alterada no backend Spring Boot 3.2 / Java 21 deste projeto. Os testes não sobem contexto Spring, não usam banco e não acessam o Supabase.

## Quando usar

- Uma lógica no backend foi finalizada (service, regra de negócio, mapper, conversor, validação, componente de sincronização).
- O usuário pede testes unitários ou testes com mock.
- Não use para testes de integração com banco, testes de controller com `MockMvc` ou alterações apenas no frontend.

## Passos

1. **Ler a classe alvo e suas dependências.** Abra a classe e tudo que ela recebe por construtor. Cada dependência vira um `@Mock`.
2. **Ler as regras antes de escrever os casos.** Liste os caminhos: sucesso, dado não encontrado, validação falhando, exceção esperada, efeitos colaterais (`save`, `delete`, chamadas a APIs externas).
3. **Localizar o arquivo de teste.** Espelhe o pacote de produção em `backend/src/test/java/...`, com o nome `NomeDaClasseTest.java`. Se o arquivo já existir, acrescente os casos novos em vez de recriar.
4. **Escrever o teste** com o padrão abaixo.
5. **Rodar só esse teste** a partir de `backend/`:
   `.\mvnw.cmd test "-Dtest=NomeDaClasseTest"`
   Confira `backend/target/surefire-reports/*NomeDaClasseTest.txt`. Se falhar, corrija e rode de novo antes de declarar o trabalho pronto.

## Padrão do arquivo

```java
@ExtendWith(MockitoExtension.class)
class CampeonatoServiceTest {

    @Mock
    private CampeonatoRepository campeonatoRepository;

    @InjectMocks
    private CampeonatoService campeonatoService;

    @Test
    void buscarPorNome_quandoExiste_retornaCampeonato() {
        // arrange: dados com Campeonato.builder() e when(...).thenReturn(...)
        // act: chamada ao método testado
        // assert: AssertJ (assertThat) e, se fizer sentido, verify(...)
    }
}
```

Regras do padrão:

- Use `@InjectMocks` quando a classe testada for um service ou component com dependências injetadas. Para um repository ou um teste que só observa o próprio mock, `@Mock` é suficiente.
- Monte entidades com `Entity.builder()` (Lombok), como em `Campeonato.builder()`.
- Use `assertThat` do AssertJ. Use `assertThatThrownBy` para exceções.
- Use `verify` para confirmar efeitos colaterais importantes, como `save` não chamado quando a validação falha. Não verifique cada chamada trivial.
- Nomes de teste no formato `metodo_quandoCondicao_resultadoEsperado`, em português, como nos testes já existentes.
- Um cenário por teste. Não use `@SpringBootTest`, `@DataJpaTest` nem banco H2 aqui.
- Não altere código de produção só para o teste passar. Se a lógica estiver errada, informe o usuário.

## Limitação a comunicar

Com repository mockado, o teste não verifica as consultas geradas pelo Spring Data nem as constraints do banco (unicidade de `nome` e `api_id`). Diga isso ao usuário quando o teste tocar em consultas ou persistência, para que ele saiba que essa parte precisa de teste de integração se for importante.

## Resposta final

Informe o arquivo criado, a lista de casos, o resultado do `mvnw test` (número de testes, falhas e erros) e a limitação acima, quando houver.
