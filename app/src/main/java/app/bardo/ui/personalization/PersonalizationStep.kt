package app.bardo.ui.personalization

/** The screens of "Personalizando o Bardo", in the order the student sees them. */
enum class PersonalizationStep {
    /** Figma "Questionário 1": "Agora vamos definir o seu perfil?" */
    INTRO,

    /** Figma "Questionário 2": "Você já tocou violão?" */
    EXPERIENCE,

    /** Figma "Questionário 3": "Qual é o seu nível?" */
    LEVEL,

    /** Figma "Questionário 4": "Qual é o objetivo?" */
    GOAL,

    /** Figma "Questionário 5": "Quanto tempo pretende praticar por dia?" */
    DAILY_TIME,

    /** Figma "Questionário 6": "Quanto tempo pretende praticar por semana?" */
    WEEKLY_DAYS,

    /** Figma "Lembrete": "Você gostaria de ativar um lembrete para tocar no Bardo?" */
    REMINDER,
}
