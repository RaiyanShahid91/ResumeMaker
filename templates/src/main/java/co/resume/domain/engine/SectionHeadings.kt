package co.resume.domain.engine

/** The headings printed on a resume, in the resume's own language (not the app's). */
data class SectionHeadings(
    val summary: String, val education: String, val work: String, val projects: String,
    val skills: String, val achievements: String, val languages: String, val interests: String,
    val hobbies: String, val declaration: String, val grade: String,
) {
    companion object {
        private val english = SectionHeadings("Summary", "Education", "Work Experience", "Projects", "Skills",
            "Achievements", "Languages", "Interests", "Hobbies", "Declaration", "Grade")

        private val others = mapOf(
            "de" to SectionHeadings("Profil", "Ausbildung", "Berufserfahrung", "Projekte", "Kenntnisse",
                "Erfolge", "Sprachen", "Interessen", "Hobbys", "Erklärung", "Note"),
            "es" to SectionHeadings("Perfil", "Formación", "Experiencia laboral", "Proyectos", "Habilidades",
                "Logros", "Idiomas", "Intereses", "Aficiones", "Declaración", "Calificación"),
            "fr" to SectionHeadings("Profil", "Formation", "Expérience professionnelle", "Projets", "Compétences",
                "Réalisations", "Langues", "Centres d'intérêt", "Loisirs", "Déclaration", "Mention"),
            "it" to SectionHeadings("Profilo", "Istruzione", "Esperienza lavorativa", "Progetti", "Competenze",
                "Risultati", "Lingue", "Interessi", "Hobby", "Dichiarazione", "Voto"),
            "pt" to SectionHeadings("Resumo", "Formação", "Experiência profissional", "Projetos", "Competências",
                "Conquistas", "Idiomas", "Interesses", "Passatempos", "Declaração", "Nota"),
            "tr" to SectionHeadings("Özet", "Eğitim", "İş Deneyimi", "Projeler", "Beceriler",
                "Başarılar", "Diller", "İlgi Alanları", "Hobiler", "Beyan", "Not"),
        )

        fun of(code: String): SectionHeadings = others[code] ?: english
    }
}
