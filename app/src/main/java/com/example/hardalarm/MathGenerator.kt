package com.example.hardalarm

object MathGenerator {

    data class Problem(
        val question: String,
        val options: List<String>,
        val correctIndex: Int
    )

    private val bank = listOf(
        // arcsin (область значений [-π/2; π/2])
        Problem("arcsin(0) = ?", listOf("0", "π/2", "π", "-π/2"), 0),
        Problem("arcsin(1/2) = ?", listOf("π/6", "π/3", "π/4", "2π/3"), 0),
        Problem("arcsin(√2/2) = ?", listOf("π/4", "π/6", "π/3", "3π/4"), 0),
        Problem("arcsin(√3/2) = ?", listOf("π/3", "π/6", "π/4", "2π/3"), 0),
        Problem("arcsin(1) = ?", listOf("π/2", "0", "π", "-π/2"), 0),
        Problem("arcsin(-1/2) = ?", listOf("-π/6", "π/6", "-π/3", "5π/6"), 0),
        Problem("arcsin(-√2/2) = ?", listOf("-π/4", "3π/4", "-π/3", "π/4"), 0),
        Problem("arcsin(-√3/2) = ?", listOf("-π/3", "2π/3", "-π/6", "4π/3"), 0),
        Problem("arcsin(-1) = ?", listOf("-π/2", "3π/2", "π/2", "0"), 0),
        Problem("3 · arcsin(√2/2) = ?", listOf("3π/4", "π/2", "π", "3π/2"), 0),
        Problem("arcsin(sin 5π/6) = ?", listOf("π/6", "5π/6", "-π/6", "π/3"), 0),
        Problem("arcsin(sin(-3π/4)) = ?", listOf("-π/4", "-3π/4", "π/4", "3π/4"), 0),

        // arccos (область значений [0; π])
        Problem("arccos(1) = ?", listOf("0", "π/2", "π", "-π/2"), 0),
        Problem("arccos(√3/2) = ?", listOf("π/6", "π/3", "π/4", "5π/6"), 0),
        Problem("arccos(√2/2) = ?", listOf("π/4", "π/6", "π/3", "3π/4"), 0),
        Problem("arccos(1/2) = ?", listOf("π/3", "π/6", "2π/3", "π/4"), 0),
        Problem("arccos(0) = ?", listOf("π/2", "0", "π", "-π/2"), 0),
        Problem("arccos(-1/2) = ?", listOf("2π/3", "-π/3", "5π/6", "π/3"), 0),
        Problem("arccos(-√2/2) = ?", listOf("3π/4", "-π/4", "π/4", "5π/4"), 0),
        Problem("arccos(-√3/2) = ?", listOf("5π/6", "-π/6", "2π/3", "π/6"), 0),
        Problem("arccos(-1) = ?", listOf("π", "0", "-π/2", "π/2"), 0),
        Problem("arccos(cos 5π/4) = ?", listOf("3π/4", "5π/4", "-π/4", "π/4"), 0),
        Problem("arccos(cos(-π/3)) = ?", listOf("π/3", "-π/3", "2π/3", "5π/3"), 0),

        // arctg (область значений (-π/2; π/2))
        Problem("arctg(0) = ?", listOf("0", "π/2", "π", "-π/4"), 0),
        Problem("arctg(1/√3) = ?", listOf("π/6", "π/3", "π/4", "2π/3"), 0),
        Problem("arctg(1) = ?", listOf("π/4", "π/2", "π/3", "0"), 0),
        Problem("arctg(√3) = ?", listOf("π/3", "π/6", "π/4", "2π/3"), 0),
        Problem("arctg(-1/√3) = ?", listOf("-π/6", "5π/6", "-π/3", "π/6"), 0),
        Problem("arctg(-1) = ?", listOf("-π/4", "3π/4", "-π/2", "π/4"), 0),
        Problem("arctg(-√3) = ?", listOf("-π/3", "2π/3", "-π/6", "5π/6"), 0),
        Problem("arctg(tg 4π/3) = ?", listOf("π/3", "4π/3", "-π/3", "2π/3"), 0),

        // arcctg (область значений (0; π))
        Problem("arcctg(√3) = ?", listOf("π/6", "π/3", "π/4", "5π/6"), 0),
        Problem("arcctg(1) = ?", listOf("π/4", "π/2", "3π/4", "0"), 0),
        Problem("arcctg(1/√3) = ?", listOf("π/3", "π/6", "2π/3", "π/4"), 0),
        Problem("arcctg(0) = ?", listOf("π/2", "0", "π", "-π/2"), 0),
        Problem("arcctg(-1/√3) = ?", listOf("2π/3", "-π/3", "5π/6", "π/3"), 0),
        Problem("arcctg(-1) = ?", listOf("3π/4", "-π/4", "π/4", "5π/4"), 0),
        Problem("arcctg(-√3) = ?", listOf("5π/6", "-π/6", "2π/3", "π/6"), 0),
        Problem("arcctg(ctg(-π/4)) = ?", listOf("3π/4", "-π/4", "π/4", "5π/4"), 0)
    )

    fun generate(count: Int = 5): List<Problem> {
        return bank.shuffled().take(count).map { item ->
            val correctAnswer = item.options[item.correctIndex]
            val shuffledOptions = item.options.shuffled()
            Problem(
                question = item.question,
                options = shuffledOptions,
                correctIndex = shuffledOptions.indexOf(correctAnswer)
            )
        }
    }
}
