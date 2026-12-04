package redisfx.tanh.rdm.ui.controller;

import atlantafx.base.theme.Styles;
import atlantafx.base.theme.Tweaks;
import javafx.application.Platform;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.event.Event;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.AnchorPane;
import org.kordamp.ikonli.feather.Feather;
import org.kordamp.ikonli.javafx.FontIcon;
import org.kordamp.ikonli.material2.Material2AL;
import org.kordamp.ikonli.material2.Material2MZ;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import redisfx.tanh.rdm.common.Constant;
import redisfx.tanh.rdm.common.util.FileUtil;
import redisfx.tanh.rdm.ui.Main;
import redisfx.tanh.rdm.ui.common.UiStyles;
import redisfx.tanh.rdm.ui.common.ValueTypeEnum;
import redisfx.tanh.rdm.ui.controller.base.BaseController;
import redisfx.tanh.rdm.ui.controller.base.BaseKeyController;
import redisfx.tanh.rdm.ui.handler.convert.ValueConverter;
import redisfx.tanh.rdm.ui.handler.convert.ValueConverters;
import redisfx.tanh.rdm.ui.handler.view.CharacterEncoding;
import redisfx.tanh.rdm.ui.handler.view.ValueViewer;
import redisfx.tanh.rdm.ui.handler.view.ValueViewers;
import redisfx.tanh.rdm.ui.handler.view.ViewerNode;
import redisfx.tanh.rdm.ui.sampler.page.custom.CustomConverterPage;
import redisfx.tanh.rdm.ui.util.GuiUtil;
import redisfx.tanh.rdm.ui.util.Util;
import java.io.File;
import java.net.URL;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.stream.Collectors;

import static redisfx.tanh.rdm.ui.util.LanguageManager.language;

/**
 * @author th
 * @version 1.0.0
 * @since 2023/8/1 14:46
 */
public class ByteArrayController extends BaseController<BaseController<?>> implements Initializable {
    private static final Logger log = LoggerFactory.getLogger(ByteArrayController.class);

    private ViewerNode viewerNode;
    private ValueConverter converter;
    protected static final String SIZE = "Size:%s";

    @FXML
    public Label size;
    @FXML
    public Label name;
    @FXML
    public ComboBox<String> characterChoiceBox;
    @FXML
    public MenuItem into;
    @FXML
    public MenuItem export;
    @FXML
    public AnchorPane root;
    @FXML
    public Button view;
    public Button copy;
    public MenuButton typeMenuButton;
    public AnchorPane valuePane;
    public MenuButton importMenu;
    public MenuButton optionMenu;
    public Menu viewerMenu;
    public Menu converterMenu;
    private ToggleGroup viewerGroup ;
    private ToggleGroup converterGroup ;
    /**
     * 菜单选中监听是否已经绑定，setByteArray会被多次调用，避免重复绑定
     */
    private boolean typeMenuTextBound;
    /**
     * 当前value的二进制
     */
    private byte[] currentValue;

    /**
     * 选中的最后的文件的父级目录
     */
    private  File lastFile;
    private MenuItem customConverterMenuItem;


    @Override
    public void initialize(URL location, ResourceBundle resources) {
        initLanguage();
        initCharacterChoiceBox();
        initTypeMenuButton();
        initListener();
        initButton();
        characterChoiceBox.setVisible(false);
        characterChoiceBox.setManaged(false);
        optionMenu.setVisible(false);
        optionMenu.setManaged(false);
        characterChoiceBox.getStyleClass().add(UiStyles.MINI_SPACE_ARROW);
        Tooltip tooltip = GuiUtil.textTooltip(characterChoiceBox.getValue());
        tooltip.textProperty().bind(characterChoiceBox.valueProperty());
        characterChoiceBox.setTooltip(tooltip);
        view.setVisible(false);
        view.setManaged(false);
        typeMenuButton.getStyleClass().addAll(Styles.BUTTON_OUTLINED,UiStyles.MINI_SPACE_ARROW);
    }



    @Override
    protected void initLanguage() {
        copy.setTooltip(GuiUtil.textTooltip(language("key.string.copy")));
        into.setText((language("key.string.import")));
        export.setText((language("key.string.export")));
        importMenu.setTooltip(GuiUtil.textTooltip(into.getText()+"/"+export.getText()));
        optionMenu.setTooltip(GuiUtil.textTooltip(language("server.search.option")));
        view.setText(language("key.string.view"));
        viewerMenu.setText(language("key.string.viewer"));
        converterMenu.setText(language("key.string.converter"));
        if(customConverterMenuItem!=null){
            customConverterMenuItem.setText(language("key.string.converter.custom"));
        }
    }

    private void initButton() {
        initButtonStyles();
        GuiUtil.setIcon(copy,new FontIcon(Feather.COPY));
        GuiUtil.setIcon(importMenu,new FontIcon(Material2AL.IMPORT_EXPORT));
        GuiUtil.setIcon(optionMenu,new FontIcon(Material2MZ.MORE_VERT));
        into.setGraphic(new FontIcon(Material2MZ.PUBLISH));
        export.setGraphic(new FontIcon(Material2AL.GET_APP));
    }
    private void initButtonStyles() {
        copy.getStyleClass().addAll(Styles.BUTTON_ICON,Styles.SUCCESS,Styles.FLAT);
        importMenu.getStyleClass().addAll(Styles.BUTTON_ICON,Tweaks.NO_ARROW,Styles.FLAT,Styles.SUCCESS);
        optionMenu.getStyleClass().addAll(Styles.BUTTON_ICON,Tweaks.NO_ARROW,Styles.FLAT,Styles.SUCCESS);

    }

    /**
     * 初始化字符集选项
     */
    private void initCharacterChoiceBox() {
        characterChoiceBox.getItems().addAll(Constant.CHARSETS);
        characterChoiceBox.setValue(StandardCharsets.UTF_8.displayName());
    }

    /**
     * 初始化类型菜单
     * 查看器、编解码器
     */
    private void initTypeMenuButton() {
        // 创建查看器组
        this.viewerGroup = new ToggleGroup();
        this.converterGroup = new ToggleGroup();
        // 添加查看器菜单项
        List<RadioMenuItem> viewerItems = ValueViewers.getInstance().names().stream()
                .map(RadioMenuItem::new)
                .peek(item -> item.setToggleGroup(viewerGroup))
                .toList();
        viewerMenu.getItems().addAll(viewerItems);
        // 添加编解码器菜单项
        RadioMenuItem defaultConverter = loadConverters();
        // 设置默认选中项（可选）,去掉默认选中，避免有抖动的感觉Text——》JSON，明显能感觉到选项的变化
//        viewerItems.getFirst().setSelected(true);
//        defaultConverter.setSelected(true);
        updateTypeMenuButtonText(viewerGroup, converterGroup);
    }

    /**
     * 重新加载编解码器选项到菜单中
     */
    private void reLoadConverters() {
        //这里只是刷新了增加的菜单，如果是删除的菜单并没有移除，移除可能造成显示问题
        Set<String> set = converterMenu.getItems().stream().map(MenuItem::getText).collect(Collectors.toSet());
        List<RadioMenuItem> converterItems = ValueConverters.getInstance().names().stream()
                .filter(set::add)
                .map(RadioMenuItem::new)
                .peek(item -> item.setToggleGroup(converterGroup))
                .toList();
        converterMenu.getItems().addAll(converterMenu.getItems().size()-2,converterItems);
    }
    /**
     * 加载编解码器选项到菜单中
     */
    private RadioMenuItem loadConverters() {
        List<RadioMenuItem> converterItems = ValueConverters.getInstance().names().stream()
                .map(RadioMenuItem::new)
                .peek(item -> item.setToggleGroup(converterGroup))
                .peek(item -> item.setDisable(!ValueConverters.getInstance().getByName(item.getText()).isAvailable()))
                .toList();
        converterMenu.getItems().addAll(converterItems);
        converterMenu.getItems().add(new SeparatorMenuItem());
        this.customConverterMenuItem = new MenuItem(language("key.string.converter.custom"));
        this.customConverterMenuItem.setOnAction(event -> Main.instance.getController().openSettings(event,CustomConverterPage.class));
        converterMenu.getItems().add(customConverterMenuItem);
        return converterItems.getFirst();
    }


    /**
     * 绑定typeMenuButton文本与选中项
     * @param viewerGroup 查看器组
     * @param converterGroup 编解码器组
     */
    private void bindTypeMenuButtonText(ToggleGroup viewerGroup, ToggleGroup converterGroup) {

        // 监听查看器组变化
        viewerGroup.selectedToggleProperty().addListener((observable, oldValue, newValue) -> {
            updateTypeMenuButtonText(viewerGroup, converterGroup);
            viewerChange(((RadioMenuItem)newValue).getText());
        });

        // 监听编解码器组变化
        converterGroup.selectedToggleProperty().addListener((observable, oldValue, newValue) -> {
            updateTypeMenuButtonText(viewerGroup, converterGroup);
            converterChange(((RadioMenuItem)newValue).getText());
        });
    }
    /**
     * 编解码器变化
     * @param newValue 新值
     */
    private void converterChange(String newValue) {
        this.converter = ValueConverters.getInstance().getByName(newValue);
        byte[] decode;
        try {
            decode = converter.decode(currentValue);
        }catch (Exception e){
            log.error("converterChange exception", e);
            decode=currentValue;
        }
        this.viewerNode.set(decode);
    }

    /**
     * 查看器变化
     * @param newValue 新值
     */
    private void viewerChange(String newValue) {
        ViewerNode node = ValueViewers.getInstance().getViewerNodeByName(newValue);
        try {
            setViewerNode(node,converter.decode(currentValue));
        }catch (Exception e){
            log.error("converterChange exception", e);
        }

    }

    /**
     * 更新typeMenuButton的文本
     * @param viewerGroup 查看器组
     * @param converterGroup 编解码器组
     */
    private void updateTypeMenuButtonText(ToggleGroup viewerGroup, ToggleGroup converterGroup) {
        StringBuilder text = new StringBuilder();

        // 获取选中的查看器
        if (viewerGroup.getSelectedToggle() != null) {
            RadioMenuItem selectedItem = (RadioMenuItem) viewerGroup.getSelectedToggle();
            text.append(selectedItem.getText());
        }

        // 获取选中的编解码器
        if (converterGroup.getSelectedToggle() != null) {
            RadioMenuItem selectedItem = (RadioMenuItem) converterGroup.getSelectedToggle();
            String converterText = selectedItem.getText();
            // 如果不是"None"，则添加到文本中
            if (!"None".equals(converterText)) {
                if (!text.isEmpty()) {
                    text.append("-");
                }
                text.append(converterText);
            }
        }
        // 设置typeMenuButton的文本
        typeMenuButton.setText(text.toString());
        typeMenuButton.setTooltip(GuiUtil.textTooltip(typeMenuButton.getText()));
    }

    /**
     * 初始化监听
     */
    private void initListener() {
        characterChoiceBoxListener();
        typeMenuButton.setOnShowing(this::typeMenuOnShowing);
    }

    /**
     * typeMenuButton点击监听
     * @param event 事件
     */
    private void typeMenuOnShowing(Event event) {
        //重新加载编解码器选项
        reLoadConverters();
    }




    /**
     * 字符集选中监听
     */
    private void characterChoiceBoxListener() {
        characterChoiceBox.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, newValue) -> {
            if(this.viewerNode instanceof CharacterEncoding ce){
                ce.change(Charset.forName(newValue));
            }
        });
    }


    /**
     * 复制值
     *
     * @param actionEvent 事件
     */
    @FXML
    public void copy(ActionEvent actionEvent) {
        if(this.viewerNode instanceof CharacterEncoding ce){
            GuiUtil.copyString(ce.text());
            GuiUtil.messageSuccess(language("alert.message.copy.success"));
        }
    }


    /**
     * 返回最新的数据
     *
     * @return 最新的数据
     */
    public byte[] getByteArray() {
        return converter.encode(viewerNode.get());
    }


    /**
     * 设置数据
     *
     * @param currentValue  数据
     */
    public void setByteArray(byte[] currentValue) {
       setByteArray(currentValue,null);
    }
    /**
     * 设置数据，并使用默认类型
     * @param currentValue  数据
     * @param type  类型
     */
    public void setByteArray(byte[] currentValue,ValueTypeEnum type) {
        //key过期或不存在时上层可能拿到null，按空值展示，避免NPE
        byte[] value = currentValue == null ? new byte[0] : currentValue;
        this.currentValue = value;
        long currentSize = value.length;
        //根据key的类型切换对应视图
        this.size.setText(String.format(SIZE, Util.convertMemorySizeStr(currentSize,2)));
        this.converter = ValueConverters.converterByValue(value);
        byte[] decode = value;
        try {
           decode = converter.decode(value);
        }catch (Exception e){
            log.error("setByteArray decode exception", e);
            GuiUtil.alert(Alert.AlertType.ERROR,e.getMessage());
        }
        ValueViewer viewer;
        if(type==null){
            viewer = ValueViewers.viewerByValue(decode);
        }else {
            viewer = ValueViewers.getInstance().getByName(type.name);
        }
        setViewerNode(viewer.newViewerNode(),decode);
        selectMenuItemByName(viewerMenu.getItems(),viewer.name());
        selectMenuItemByName(converterMenu.getItems(),converter.name());
        // 监听选中事件，绑定typeMenuButton文本
        updateTypeMenuButtonText(viewerGroup, converterGroup);
        if (!typeMenuTextBound) {
            bindTypeMenuButtonText(viewerGroup, converterGroup);
            typeMenuTextBound = true;
        }
    }

    /**
     * 选择菜单项
     * @param items 所有菜单项
     * @param name 名字
     */
    private void selectMenuItemByName(ObservableList<MenuItem> items, String name) {
        for (MenuItem item : items) {
            if (item.getText().equals(name) && item instanceof RadioMenuItem rmi) {
                rmi.setSelected(true);
                return;
            }
        }
    }

    /**
     * 设置查看器节点
     * @param viewerNode 节点
     * @param decode 解码数据
     */
    private void setViewerNode(ViewerNode viewerNode, byte[] decode) {
            this.viewerNode = viewerNode;
        if(viewerNode instanceof CharacterEncoding node){
            node.init(Charset.forName(characterChoiceBox.getValue()));
            characterChoiceBox.setVisible(true);
            characterChoiceBox.setManaged(true);
        }else {
            characterChoiceBox.setVisible(false);
            characterChoiceBox.setManaged(false);
        }
        if(viewerNode.options().isEmpty()){
            optionMenu.setVisible(false);
            optionMenu.setManaged(false);
        }else {
            optionMenu.setVisible(true);
            optionMenu.setManaged(true);
            optionMenu.getItems().clear();
            optionMenu.getItems().addAll(viewerNode.options());
        }
        //延迟设置，数据加载之前就把加载类型先显示
        Platform.runLater(() -> {
            viewerNode.set(decode);
        });
        Node content = viewerNode.view();
        valuePane.getChildren().clear();
        valuePane.getChildren().add(content);
        AnchorPane.setTopAnchor(content, 0.0);
        AnchorPane.setBottomAnchor(content, 0.0);
        AnchorPane.setRightAnchor(content, 0.0);
        AnchorPane.setLeftAnchor(content, 0.0);
    }



    /**
     * 设置名称
     *
     * @param key 名称
     */
    public void setName(String key) {
        this.name.setText(key);

    }

    /**
     * 查看
     * @param actionEvent  事件
     */
    @FXML
    public void view(ActionEvent actionEvent) {
//        Parent view = this.type.handler.view(this.currentValue, Charset.forName(characterChoiceBox.getValue()));
//        Scene scene = new Scene(view);
//        Stage stage=new Stage();
//        stage.initStyle(StageStyle.DECORATED);
//        stage.initModality(Modality.WINDOW_MODAL);
//        stage.setMaximized(false);
//        stage.getIcons().add(GuiUtil.ICON_REDIS);
//        stage.initOwner(root.getScene().getWindow());
//        stage.setScene(scene);
//        stage.setTitle(String.format("View Of %s",this.type.name ));
//        stage.show();


    }

    /**
     * 导入文件
     * @param actionEvent  事件
     */
    public void into(ActionEvent actionEvent) {
        File file = GuiUtil.fileChoose(this.root.getScene().getWindow(), lastFile);
        if(file==null){
            return;
        }
        lastFile=file.getParentFile();
        byte[] bytes = FileUtil.file2byte(file);
        this.viewerNode.set(bytes);
        GuiUtil.messageImportSuccess();
    }

    /**
     * 导出文件
     * @param actionEvent  事件
     */
    public void export(ActionEvent actionEvent) {
        BaseKeyController parentController = (BaseKeyController) this.parentController;
        File file = GuiUtil.saveFileChoose(this.root.getScene().getWindow(), lastFile, parentController.getParameter().getKey().replaceAll(":","_"));
        if(file==null){
            return;
        }
        FileUtil.byteWrite2file(this.currentValue,file.getAbsolutePath());
        GuiUtil.messageExportSuccess();
    }
}
