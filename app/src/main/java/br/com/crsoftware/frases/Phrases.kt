package br.com.crsoftware.frases

/** Uma frase motivacional com seu autor. */
data class Phrase(val text: String, val author: String)

/** Lista de frases embutida no app (offline). */
object PhraseData {
    val all: List<Phrase> = listOf(
        Phrase("Você não precisa ver a escada inteira, só precisa dar o primeiro passo.", "Martin Luther King Jr."),
        Phrase("A melhor maneira de começar é parar de falar e começar a fazer.", "Walt Disney"),
        Phrase("Você precisa acreditar em si mesmo quando ninguém mais acredita.", "Serena Williams"),
        Phrase("É só quando arriscamos que nossa vida melhora.", "Walter Anderson"),
        Phrase("Não podemos resolver problemas com o mesmo pensamento que os criou.", "Albert Einstein"),
        Phrase("O sucesso é a soma de pequenos esforços repetidos dia após dia.", "Robert Collier"),
        Phrase("A única maneira de fazer um ótimo trabalho é amar o que você faz.", "Steve Jobs"),
        Phrase("O futuro depende do que você faz hoje.", "Mahatma Gandhi"),
        Phrase("Acredite que você pode e você já está no meio do caminho.", "Theodore Roosevelt"),
        Phrase("A persistência é o caminho do êxito.", "Charles Chaplin"),
        Phrase("Tudo parece impossível até que seja feito.", "Nelson Mandela"),
        Phrase("A maior glória não é nunca cair, mas levantar-se a cada queda.", "Confúcio"),
        Phrase("Somos o que fazemos repetidamente. A excelência, então, não é um ato, mas um hábito.", "Aristóteles"),
        Phrase("Eu não falhei. Apenas descobri dez mil maneiras que não funcionam.", "Thomas Edison"),
        Phrase("Se você pensa que pode ou pensa que não pode, de qualquer forma você está certo.", "Henry Ford"),
        Phrase("O sucesso é ir de fracasso em fracasso sem perder o entusiasmo.", "Winston Churchill"),
        Phrase("Não podemos fazer grandes coisas, apenas pequenas coisas com grande amor.", "Madre Teresa de Calcutá"),
        Phrase("Não reze por uma vida fácil, reze para ter força para suportar uma difícil.", "Bruce Lee"),
        Phrase("Nada vai funcionar a menos que você o faça.", "Maya Angelou"),
        Phrase("No que diz respeito ao empenho, ao compromisso, ao esforço e à dedicação, não existe meio termo.", "Ayrton Senna"),
        Phrase("O sucesso não é acidente. É trabalho duro, perseverança, aprendizado, estudo e sacrifício.", "Pelé"),
        Phrase("A melhor hora para começar era ontem. A segunda melhor é agora.", "Provérbio chinês"),
        Phrase("Cada manhã é uma chance nova de recomeçar.", "C.R Software"),
        Phrase("O primeiro passo é sempre o mais difícil — e o mais importante.", "C.R Software"),
        Phrase("Não desista no meio do caminho: o fim pode estar logo ali.", "C.R Software"),
        Phrase("Pequenos passos todos os dias levam longe.", "C.R Software"),
        Phrase("Sua força é maior do que qualquer dificuldade.", "C.R Software"),
        Phrase("Hoje é o dia certo para começar.", "C.R Software"),
        Phrase("Quem planta esforço, colhe resultado.", "C.R Software"),
        Phrase("Não espere a motivação chegar: comece e ela vem junto.", "C.R Software"),
        Phrase("Acredite no seu trabalho e o resultado aparece.", "C.R Software"),
        Phrase("Um dia de cada vez, um passo de cada vez.", "C.R Software"),
        Phrase("O sol nasce para todos — aproveite o seu dia.", "C.R Software"),
        Phrase("Coragem não é não ter medo, é seguir mesmo com medo.", "C.R Software"),
        Phrase("Seu sonho vale o esforço de todos os dias.", "C.R Software"),
        Phrase("Levante, sacuda a poeira e tente de novo.", "C.R Software")
    )
}

/** Lógica pura (sem Android), testável na JVM. */
object PhraseLogic {
    /** Índice da frase do dia: um por dia, sempre a mesma no mesmo dia. */
    fun phraseOfDayIndex(epochDay: Long, size: Int): Int {
        if (size <= 0) return 0
        val d = ((epochDay % size) + size) % size
        return d.toInt()
    }

    /** Dia atual em dias desde 01/01/1970 (UTC). */
    fun todayEpochDay(nowMillis: Long): Long = nowMillis / 86_400_000L

    /** Texto montado para o compartilhamento. */
    fun shareText(p: Phrase): String =
        "“${p.text}”\n— ${p.author}\n\nvia Frases C.R"

    /** Busca por palavra na frase ou no autor (sem acento importa pouco: compara minúsculo). */
    fun search(phrases: List<Phrase>, query: String): List<Int> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return phrases.indices.toList()
        return phrases.indices.filter {
            phrases[it].text.lowercase().contains(q) ||
                phrases[it].author.lowercase().contains(q)
        }
    }
}

/** Manipulação pura das listas de favoritos e recentes (guardadas como texto). */
object StoreLogic {
    fun toggleFavorite(saved: Set<Int>, id: Int): Set<Int> =
        if (saved.contains(id)) saved - id else saved + id

    /** Coloca o id no começo, sem repetir, no máximo [max] itens. */
    fun addRecent(recent: List<Int>, id: Int, max: Int = 20): List<Int> =
        (listOf(id) + recent.filter { it != id }).take(max)

    fun encodeInts(ids: Collection<Int>): String = ids.joinToString(",")
    fun decodeInts(s: String?): List<Int> =
        if (s.isNullOrBlank()) emptyList()
        else s.split(",").mapNotNull { it.trim().toIntOrNull() }
}
