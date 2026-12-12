package com.example.floatingsecure.model

enum class ServiceCategory {
    AI,
    GOOGLE
}

enum class WebServiceItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val url: String,
    val category: ServiceCategory,
    val preferExternalBrowser: Boolean = false
) {
    GEMINI(
        id = "gemini",
        title = "Google Gemini",
        subtitle = "Asisten AI multimodal resmi Google",
        url = "https://gemini.google.com",
        category = ServiceCategory.AI
    ),
    CHATGPT(
        id = "chatgpt",
        title = "ChatGPT",
        subtitle = "Antarmuka web resmi OpenAI",
        url = "https://chatgpt.com",
        category = ServiceCategory.AI
    ),
    GOOGLE_SEARCH(
        id = "google_search",
        title = "Google Search",
        subtitle = "Pencarian web cepat di jendela melayang",
        url = "https://www.google.com",
        category = ServiceCategory.GOOGLE
    ),
    GOOGLE_IMAGES(
        id = "google_images",
        title = "Google Images",
        subtitle = "Pencarian gambar & visual resmi Google",
        url = "https://images.google.com",
        category = ServiceCategory.GOOGLE
    ),
    GOOGLE_TRANSLATE(
        id = "google_translate",
        title = "Google Translate",
        subtitle = "Terjemahan bahasa instan di atas aplikasi lain",
        url = "https://translate.google.com",
        category = ServiceCategory.GOOGLE
    ),
    GOOGLE_MAPS(
        id = "google_maps",
        title = "Google Maps",
        subtitle = "Peta, lokasi & rute perjalanan",
        url = "https://maps.google.com",
        category = ServiceCategory.GOOGLE
    ),
    GOOGLE_DRIVE(
        id = "google_drive",
        title = "Google Drive",
        subtitle = "Akses file & dokumen cloud resmi",
        url = "https://drive.google.com",
        category = ServiceCategory.GOOGLE
    ),
    YOUTUBE(
        id = "youtube",
        title = "YouTube",
        subtitle = "Tonton video & musik sambil multitasking",
        url = "https://m.youtube.com",
        category = ServiceCategory.GOOGLE
    );

    companion object {
        fun fromId(id: String): WebServiceItem {
            return entries.find { it.id == id } ?: GOOGLE_SEARCH
        }

        fun byCategory(category: ServiceCategory): List<WebServiceItem> {
            return entries.filter { it.category == category }
        }
    }
}
