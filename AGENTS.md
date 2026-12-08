# Manutenção do fork pessoal

- Trabalhe em `NingenMaedre/mihon-ds-more-local-one`. Use a branch experimental para alterações e abra PRs em rascunho para a `main` deste fork. Merge, tags de release e publicação exigem uma solicitação explícita.
- Preserve o leitor tradicional, dois displays, progresso, histórico, biblioteca, fontes e downloads. Qualquer migração de dados ou novo applicationId exige análise prévia de compatibilidade.
- Use o seletor Android e concessões de leitura por pasta para os arquivos locais. Mantenha I/O, renderização e decodificação fora da interface. Cubra regressões relevantes com testes.
- Use a variante debug para os testes pessoais e os comandos em [TESTING.md](TESTING.md). Mantenha a telemetria e o atualizador fora da compilação experimental. Registre separadamente build, testes automatizados e testes manuais executados.
- Preserve `LICENSE`, atribuições, avisos de copyright e os textos de licença em `app/src/main/assets/notices`. Ao atualizar o `NOTICE`, atualize também a cópia embutida. Verifique a licença e o hash de modelos e ativos antes de redistribuir.
- Mantenha APKs experimentais restritos ao proprietário. O workflow experimental só envia o APK como artifact em repositório privado e usa a chave debug do runner.
