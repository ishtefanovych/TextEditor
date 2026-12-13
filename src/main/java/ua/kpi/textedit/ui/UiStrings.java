package ua.kpi.textedit.ui;

import javax.swing.UIManager;
import java.util.Map;

public final class UiStrings {

    private static final Map<String, String> STRINGS = Map.ofEntries(
            Map.entry("OptionPane.yesButtonText", "Так"),
            Map.entry("OptionPane.noButtonText", "Ні"),
            Map.entry("OptionPane.cancelButtonText", "Скасувати"),
            Map.entry("OptionPane.okButtonText", "OK"),
            Map.entry("OptionPane.inputDialogTitle", "Введення"),
            Map.entry("OptionPane.messageDialogTitle", "Повідомлення"),
            Map.entry("OptionPane.titleText", "Виберіть дію"),
            Map.entry("FileChooser.openDialogTitleText", "Відкрити"),
            Map.entry("FileChooser.saveDialogTitleText", "Зберегти як"),
            Map.entry("FileChooser.openButtonText", "Відкрити"),
            Map.entry("FileChooser.saveButtonText", "Зберегти"),
            Map.entry("FileChooser.cancelButtonText", "Скасувати"),
            Map.entry("FileChooser.openButtonToolTipText", "Відкрити вибраний файл"),
            Map.entry("FileChooser.saveButtonToolTipText", "Зберегти файл"),
            Map.entry("FileChooser.cancelButtonToolTipText", "Закрити вікно"),
            Map.entry("FileChooser.lookInLabelText", "Папка:"),
            Map.entry("FileChooser.saveInLabelText", "Зберегти в:"),
            Map.entry("FileChooser.fileNameLabelText", "Ім'я файлу:"),
            Map.entry("FileChooser.folderNameLabelText", "Ім'я папки:"),
            Map.entry("FileChooser.filesOfTypeLabelText", "Тип файлів:"),
            Map.entry("FileChooser.acceptAllFileFilterText", "Усі файли"),
            Map.entry("FileChooser.upFolderToolTipText", "На рівень вище"),
            Map.entry("FileChooser.homeFolderToolTipText", "Домашня папка"),
            Map.entry("FileChooser.newFolderToolTipText", "Створити папку"),
            Map.entry("FileChooser.listViewButtonToolTipText", "Список"),
            Map.entry("FileChooser.detailsViewButtonToolTipText", "Таблиця"),
            Map.entry("FileChooser.viewMenuButtonToolTipText", "Вигляд"),
            Map.entry("FileChooser.viewMenuLabelText", "Вигляд"),
            Map.entry("FileChooser.listViewActionLabelText", "Список"),
            Map.entry("FileChooser.detailsViewActionLabelText", "Таблиця"),
            Map.entry("FileChooser.refreshActionLabelText", "Оновити"),
            Map.entry("FileChooser.newFolderActionLabelText", "Нова папка"),
            Map.entry("FileChooser.fileNameHeaderText", "Ім'я"),
            Map.entry("FileChooser.fileSizeHeaderText", "Розмір"),
            Map.entry("FileChooser.fileTypeHeaderText", "Тип"),
            Map.entry("FileChooser.fileDateHeaderText", "Змінено"),
            Map.entry("FileChooser.fileAttrHeaderText", "Атрибути"));

    private UiStrings() {
    }

    public static void install() {
        STRINGS.forEach(UIManager::put);
    }
}
