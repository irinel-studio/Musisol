# PlayerDeMusica

Player de música offline para Android. A especificação está em [SPEC.md](SPEC.md).

## Como gerar o APK

A build roda no GitHub Actions a cada envio de código.

1. Abra a aba **Actions** do repositório.
2. Entre na execução mais recente de **Build APK**.
3. Baixe o artefato **PlayerDeMusica-debug** e instale o APK no celular.

Cada execução assina o APK de debug com uma chave nova. Para instalar uma versão
sobre a outra, será preciso configurar uma chave fixa como segredo do repositório;
até lá, desinstale a versão anterior antes.
