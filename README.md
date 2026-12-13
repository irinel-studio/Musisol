# Musisol

Player de música offline para Android. A especificação está em [SPEC.md](SPEC.md).

## Como gerar o APK

A build roda no GitHub Actions a cada envio de código.

1. Abra a aba **Actions** do repositório.
2. Entre na execução mais recente de **Build APK**.
3. Baixe o artefato **Musisol** e instale o APK no celular. O **Musisol-debug** é uma reserva para comparar.

As versões publicadas ficam em [Releases](https://github.com/irinel-studio/Musisol/releases).

## Chave de assinatura

Todos os APKs são assinados com uma única chave, para uma versão instalar sobre a
outra. Para criá-la (ou reenviá-la ao GitHub), execute na pasta do projeto:

```powershell
.\scripts\criar-chave.ps1
```

A chave fica em `Documentos\PlayerDeMusica-chave`, fora do repositório. Guarde uma
cópia dela e da senha: sem os dois, não é possível atualizar o app instalado.
Sem a chave configurada, a build compila o código mas não publica APK.
