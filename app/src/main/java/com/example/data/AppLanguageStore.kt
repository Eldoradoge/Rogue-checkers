package com.example.data

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import java.util.Locale

enum class AppLanguage(
    val tag: String,
    val nativeLabel: String,
    val englishLabel: String,
) {
    ENGLISH("en", "English", "English"),
    SPANISH("es", "Español", "Spanish"),
    FRENCH("fr", "Français", "French"),
    GERMAN("de", "Deutsch", "German"),
    PORTUGUESE("pt", "Português", "Portuguese"),
    JAPANESE("ja", "日本語", "Japanese"),
    KOREAN("ko", "한국어", "Korean"),
    CHINESE("zh", "中文", "Chinese");

    companion object {
        fun fromTag(raw: String?): AppLanguage {
            if (raw.isNullOrBlank()) return ENGLISH
            val normalized = raw.trim().lowercase(Locale.ROOT)
            return entries.firstOrNull { normalized == it.tag || normalized.startsWith("${it.tag}-") || normalized.startsWith("${it.tag}_") }
                ?: ENGLISH
        }
    }
}

data class TitleLocalizedStrings(
    val tagline: String,
    val start: String,
    val settings: String,
    val settingsTitle: String,
    val languageSection: String,
    val languageSubtitle: String,
    val accountSection: String,
    val createOrEditAccount: String,
    val editAvatar: String,
    val accountNote: String,
    val syncSection: String,
    val linkCloudDrive: String,
    val syncNow: String,
    val loadSaveFile: String,
    val unlink: String,
    val localOnlyStatus: String,
    val saveLoadedPrefix: String,
    val readyToPlay: String,
    val eulaLabel: String,
    val close: String,
)

object AppLanguageStore {
    private const val PREFS_NAME = "rogue_checkers_audio_prefs"
    private const val PREF_LANGUAGE_TAG = "app_language_tag"

    fun load(context: Context): AppLanguage {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getString(PREF_LANGUAGE_TAG, null)
        if (!saved.isNullOrBlank()) return AppLanguage.fromTag(saved)
        return AppLanguage.fromTag(Locale.getDefault().language)
    }

    fun save(context: Context, language: AppLanguage) {
        val appContext = context.applicationContext
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(PREF_LANGUAGE_TAG, language.tag)
            .commit()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching {
                val localeManager = appContext.getSystemService(LocaleManager::class.java)
                localeManager?.applicationLocales = LocaleList.forLanguageTags(language.tag)
            }
        }
    }

    fun titleStrings(language: AppLanguage): TitleLocalizedStrings = when (language) {
        AppLanguage.ENGLISH -> TitleLocalizedStrings(
            tagline = "Bind Curses. Claim the Crypt.",
            start = "START",
            settings = "Settings",
            settingsTitle = "Main Settings",
            languageSection = "LANGUAGE",
            languageSubtitle = "Choose your preferred display language.",
            accountSection = "ACCOUNT",
            createOrEditAccount = "Create / Edit Profile",
            editAvatar = "Change Avatar",
            accountNote = "Stored locally on this device and backed up automatically when linked.",
            syncSection = "CLOUD SYNC & BACKUP",
            linkCloudDrive = "Save & Link Cloud Drive",
            syncNow = "Sync Now",
            loadSaveFile = "Load Save File",
            unlink = "Unlink",
            localOnlyStatus = "Local save active • Link a cloud drive file to sync across devices.",
            saveLoadedPrefix = "Save ready",
            readyToPlay = "Ready to enter",
            eulaLabel = "EULA & Data Policy",
            close = "Done",
        )
        AppLanguage.SPANISH -> TitleLocalizedStrings(
            tagline = "Ata Maldiciones. Conquista la Cripta.",
            start = "INICIAR",
            settings = "Ajustes",
            settingsTitle = "Ajustes Principales",
            languageSection = "IDIOMA",
            languageSubtitle = "Elige el idioma de la aplicación.",
            accountSection = "CUENTA",
            createOrEditAccount = "Crear / Editar Perfil",
            editAvatar = "Cambiar Avatar",
            accountNote = "Guardado localmente y respaldado automáticamente al vincular tu nube.",
            syncSection = "SINCRONIZACIÓN",
            linkCloudDrive = "Guardar y Vincular Nube",
            syncNow = "Sincronizar",
            loadSaveFile = "Cargar Guardado",
            unlink = "Desvincular",
            localOnlyStatus = "Guardado local activo • Vincula un archivo en la nube para sincronizar.",
            saveLoadedPrefix = "Partida lista",
            readyToPlay = "Listo para jugar",
            eulaLabel = "EULA y Privacidad",
            close = "Listo",
        )
        AppLanguage.FRENCH -> TitleLocalizedStrings(
            tagline = "Liez les Malédictions. Prenez la Crypte.",
            start = "COMMENCER",
            settings = "Paramètres",
            settingsTitle = "Paramètres Principaux",
            languageSection = "LANGUE",
            languageSubtitle = "Choisissez la langue d'affichage.",
            accountSection = "COMPTE",
            createOrEditAccount = "Créer / Modifier Profil",
            editAvatar = "Changer l'Avatar",
            accountNote = "Enregistré localement et sauvegardé automatiquement via votre cloud.",
            syncSection = "SYNCHRONISATION",
            linkCloudDrive = "Lier un Fichier Cloud",
            syncNow = "Synchroniser",
            loadSaveFile = "Charger Sauvegarde",
            unlink = "Dissocier",
            localOnlyStatus = "Sauvegarde locale active • Liez un fichier cloud pour synchroniser.",
            saveLoadedPrefix = "Sauvegarde prête",
            readyToPlay = "Prêt à jouer",
            eulaLabel = "CLUF & Confidentialité",
            close = "Fermer",
        )
        AppLanguage.GERMAN -> TitleLocalizedStrings(
            tagline = "Binde Flüche. Erobere die Krypta.",
            start = "STARTEN",
            settings = "Einstellungen",
            settingsTitle = "Haupteinstellungen",
            languageSection = "SPRACHE",
            languageSubtitle = "Wähle deine bevorzugte Sprache.",
            accountSection = "KONTO",
            createOrEditAccount = "Profil erstellen / bearbeiten",
            editAvatar = "Avatar ändern",
            accountNote = "Lokal gespeichert und bei Verknüpfung automatisch gesichert.",
            syncSection = "SYNCHRONISATION",
            linkCloudDrive = "Cloud-Datei verknüpfen",
            syncNow = "Jetzt synchronisieren",
            loadSaveFile = "Spielstand laden",
            unlink = "Trennen",
            localOnlyStatus = "Lokaler Spielstand aktiv • Cloud-Datei für Sync verknüpfen.",
            saveLoadedPrefix = "Spielstand bereit",
            readyToPlay = "Bereit zum Start",
            eulaLabel = "EULA & Datenschutz",
            close = "Fertig",
        )
        AppLanguage.PORTUGUESE -> TitleLocalizedStrings(
            tagline = "Aprisione Maldições. Conquiste a Cripta.",
            start = "INICIAR",
            settings = "Configurações",
            settingsTitle = "Configurações Principais",
            languageSection = "IDIOMA",
            languageSubtitle = "Escolha seu idioma preferido.",
            accountSection = "CONTA",
            createOrEditAccount = "Criar / Editar Perfil",
            editAvatar = "Alterar Avatar",
            accountNote = "Salvo localmente e protegido automaticamente ao vincular sua nuvem.",
            syncSection = "SINCRONIZAÇÃO",
            linkCloudDrive = "Salvar e Vincular Nuvem",
            syncNow = "Sincronizar",
            loadSaveFile = "Carregar Save",
            unlink = "Desvincular",
            localOnlyStatus = "Save local ativo • Vincule um arquivo na nuvem para sincronizar.",
            saveLoadedPrefix = "Save pronto",
            readyToPlay = "Pronto para jogar",
            eulaLabel = "EULA e Privacidade",
            close = "Concluir",
        )
        AppLanguage.JAPANESE -> TitleLocalizedStrings(
            tagline = "呪いを縛り、地下墓地を制覇せよ。",
            start = "スタート",
            settings = "設定",
            settingsTitle = "メイン設定",
            languageSection = "言語設定",
            languageSubtitle = "表示言語を選択してください。",
            accountSection = "アカウント",
            createOrEditAccount = "プロフィール作成・編集",
            editAvatar = "アイコン変更",
            accountNote = "端末に保存され、クラウド連携時は自動バックアップされます。",
            syncSection = "同期とバックアップ",
            linkCloudDrive = "クラウドに保存して連携",
            syncNow = "今すぐ同期",
            loadSaveFile = "セーブ読込",
            unlink = "連携解除",
            localOnlyStatus = "ローカル保存有効 • クラウド連携で別端末と同期できます。",
            saveLoadedPrefix = "セーブあり",
            readyToPlay = "プレイ準備完了",
            eulaLabel = "利用規約・データ方針",
            close = "完了",
        )
        AppLanguage.KOREAN -> TitleLocalizedStrings(
            tagline = "저주를 묶고 지하묘지를 정복하세요.",
            start = "시작하기",
            settings = "설정",
            settingsTitle = "메인 설정",
            languageSection = "언어 설정",
            languageSubtitle = "표시할 언어를 선택하세요.",
            accountSection = "계정",
            createOrEditAccount = "프로필 생성 / 편집",
            editAvatar = "아바타 변경",
            accountNote = "기기에 로컬 저장되며 클라우드 연결 시 자동 백업됩니다.",
            syncSection = "클라우드 동기화",
            linkCloudDrive = "클라우드 저장 및 연결",
            syncNow = "지금 동기화",
            loadSaveFile = "저장 파일 불러오기",
            unlink = "연결 해제",
            localOnlyStatus = "로컬 저장 활성 • 클라우드 파일 연결로 기기 간 동기화하세요.",
            saveLoadedPrefix = "저장됨",
            readyToPlay = "플레이 준비 완료",
            eulaLabel = "약관 및 데이터 정책",
            close = "완료",
        )
        AppLanguage.CHINESE -> TitleLocalizedStrings(
            tagline = "束缚诅咒，征服地穴。",
            start = "开始游戏",
            settings = "设置",
            settingsTitle = "主界面设置",
            languageSection = "语言设置",
            languageSubtitle = "选择你偏好的显示语言。",
            accountSection = "账号",
            createOrEditAccount = "创建 / 编辑资料",
            editAvatar = "更换头像",
            accountNote = "保存在本地设备，绑定云盘后会自动备份。",
            syncSection = "云同步与备份",
            linkCloudDrive = "保存并绑定云盘",
            syncNow = "立即同步",
            loadSaveFile = "读取存档",
            unlink = "解除绑定",
            localOnlyStatus = "本地存档已启用 • 绑定云盘文件即可跨设备同步。",
            saveLoadedPrefix = "存档已就绪",
            readyToPlay = "准备就绪",
            eulaLabel = "用户协议与隐私说明",
            close = "完成",
        )
    }
}
