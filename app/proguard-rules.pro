# O TagLib é código nativo que cria estas classes pelo nome: o R8 não pode tirá-las nem renomeá-las.
-keep class com.kyant.taglib.** { *; }

# Os nomes ficam legíveis nos relatórios de erro.
-dontobfuscate
