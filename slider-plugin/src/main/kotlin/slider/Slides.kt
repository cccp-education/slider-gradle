package slider

public object Slides {
    public object RevealJsSlides {
        public const val GROUP_TASK_SLIDER: String = "slider"
        public const val TASK_ASCIIDOCTOR_REVEALJS: String = "asciidoctorRevealJs"
        public const val TASK_CLEAN_SLIDES_BUILD: String = "cleanBuild"
        public const val TASK_INIT_SLIDES: String = "initSlides"
        public const val TASK_DASHBOARD_SLIDES_BUILD: String = "generateDashboard"
        public const val TASK_PUBLISH_SLIDES: String = "deploySlides"
        public const val BUILD_GRADLE_KEY: String = "build-gradle"
        public const val ENDPOINT_URL_KEY: String = "endpoint-url"
        public const val SOURCE_HIGHLIGHTER_KEY: String = "source-highlighter"
        public const val CODERAY_CSS_KEY: String = "coderay-css"
        public const val IMAGEDIR_KEY: String = "imagesdir"
        public const val TOC_KEY: String = "toc"
        public const val ICONS_KEY: String = "icons"
        public const val SETANCHORS_KEY: String = "setanchors"
        public const val IDPREFIX_KEY: String = "idprefix"
        public const val IDSEPARATOR_KEY: String = "idseparator"
        public const val DOCINFO_KEY: String = "docinfo"
        public const val REVEALJS_THEME_KEY: String = "revealjs_theme"
        public const val REVEALJS_CUSTOMCSS_KEY: String = "revealjs_customcss"
        public const val REVEALJS_TRANSITION_KEY: String = "revealjs_transition"
        public const val REVEALJS_HISTORY_KEY: String = "revealjs_history"
        public const val REVEALJS_SLIDENUMBER_KEY: String = "revealjs_slideNumber"
        public const val TASK_SERVE_SLIDES: String = "serveSlides"
        public const val TASK_VISUAL_TEST: String = "visualTest"
        public const val TASK_INSTALL_PLAYWRIGHT: String = "installPlaywright"
        public const val TASK_GENERATE_REVEAL_UI_MESSAGES: String = "generateRevealUiMessages"
        public const val REVEAL_I18N_OUTPUT_DIR: String = "reveal-i18n"
        public const val TASK_TRANSLATE_DECK: String = "translateDeck"
        public const val TASK_GENERATE_DECK_PIPELINE: String = "generateDeckPipeline"
    }

    public object Serve {
        public const val PACKAGE_NAME: String = "serve"
        public const val VERSION: String = "14.2.4"
        public const val SERVE_DEP: String = "$PACKAGE_NAME@$VERSION"
    }

    public object Slide {
        public const val SLIDES_FOLDER: String = "slides"
        public const val IMAGES: String = "images"
        public const val DEFAULT_SLIDES_FOLDER: String = "misc"
        public const val SLIDES_CONTEXT_YML: String = "slides-context.yml"
    }
}
