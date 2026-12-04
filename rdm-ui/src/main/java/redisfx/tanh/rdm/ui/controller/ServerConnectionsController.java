package redisfx.tanh.rdm.ui.controller;

import atlantafx.base.theme.Styles;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.AnchorPane;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import redisfx.tanh.rdm.redis.Message;
import redisfx.tanh.rdm.redis.RedisConfig;
import redisfx.tanh.rdm.redis.RedisContext;
import redisfx.tanh.rdm.redis.RedisFactorySingleton;
import redisfx.tanh.rdm.redis.exceptions.RedisException;
import redisfx.tanh.rdm.ui.Main;
import redisfx.tanh.rdm.ui.common.Applications;
import redisfx.tanh.rdm.ui.common.Constant;
import redisfx.tanh.rdm.ui.controller.base.BaseWindowController;
import redisfx.tanh.rdm.ui.entity.config.ConnectionServerNode;
import redisfx.tanh.rdm.ui.util.GuiUtil;
import redisfx.tanh.rdm.ui.util.SvgManager;

import java.io.IOException;

import static redisfx.tanh.rdm.ui.util.LanguageManager.language;

/**
 * 服务连接控制层
 *
 * @author th
 * @version 1.0.0
 */
public class ServerConnectionsController extends BaseWindowController<MainController> {
    private static final Logger log = LoggerFactory.getLogger(ServerConnectionsController.class);
    @FXML
    public AnchorPane root;
    /**
     * 上边栏的按钮父节点
     */
    @FXML
    public ToolBar buttonsHbox;
    /**
     * 右键菜单
     */
    @FXML
    public ContextMenu contextMenu;
    @FXML
    public Button bottomConnectButton;

    @FXML
    public TreeView<ConnectionServerNode> treeView;
    public Button connect;
    @FXML
    public Button newGroup;
    @FXML
    public Button newConnection;
    @FXML
    public Button edit;
    @FXML
    public Button rename;
    public Button delete;
    public Button cancel;
    public MenuItem menuConnect;
    public MenuItem menuNewGroup;
    public MenuItem menuNewConnect;
    public MenuItem menuEdit;
    public MenuItem menuRename;
    public MenuItem menuDelete;
    public MenuItem menuCancelSelect;


    /**
     * 被选中节点
     */
    private ConnectionServerNode selectedNode;


    @FXML
    public void initialize() {
        initLanguage();
        initButton();
        initListener();
        initTreeView();
    }

    protected void initLanguage() {
        connect.setTooltip(GuiUtil.textTooltip(language("main.file.connect.connect")));
        newGroup.setTooltip(GuiUtil.textTooltip(language("main.file.connect.newGroup")));
        newConnection.setTooltip(GuiUtil.textTooltip(language("main.file.connect.newConnect")));
        edit.setTooltip(GuiUtil.textTooltip(language("main.file.connect.edit")));
        rename.setTooltip(GuiUtil.textTooltip(language("main.file.connect.rename")));
        delete.setTooltip(GuiUtil.textTooltip(language("main.file.connect.delete")));
        menuConnect.setText(language("main.file.connect.connect"));
        menuNewGroup.setText(language("main.file.connect.newGroup"));
        menuNewConnect.setText(language("main.file.connect.newConnect"));
        menuEdit.setText(language("main.file.connect.edit"));
        menuRename.setText(language("main.file.connect.rename"));
        menuDelete.setText(language("main.file.connect.delete"));
        menuCancelSelect.setText(language("main.file.connect.cancel.select"));
        bottomConnectButton.setText(language("main.file.connect.connect"));
        cancel.setText(language("common.close"));
    }

    private void initButton() {
        initButtonIcon();
        initButtonStyles();

    }

    private void initButtonStyles() {
        addButtonStyles(connect,newGroup,newConnection,edit,rename,delete);
        bottomConnectButton.getStyleClass().addAll(Styles.ACCENT);

    }

    private void addButtonStyles(Button... button) {
        for (Button bu : button) {
            bu.getStyleClass().addAll( Styles.BUTTON_ICON,Styles.FLAT);
        }

    }

    private void initButtonIcon() {
        SvgManager.load(this,connect,"/svg/databaseLink/databaseLink.svg");
        SvgManager.load(this,newGroup,"/svg/newFolder/newFolder.svg");
        SvgManager.load(this,newConnection,"/svg/addFile/addFile.svg");
        SvgManager.load(this,edit,"/svg/editFolder/editFolder.svg");
        SvgManager.load(this,rename,"/svg/suggestedRefactoringBulb/suggestedRefactoringBulb.svg");
        SvgManager.load(this,delete,"/svg/delete/delete.svg");

    }

    private void initListener() {
        treeViewListener();
    }

    private void treeViewListener() {
        buttonIsShowAndSetSelectNode();
        doubleClicked();

    }

    /**
     * treeView双击事件
     * 如果双击节点为连接,则进行连接redis
     */
    private void doubleClicked() {
        // 添加鼠标点击事件处理器
        treeView.setOnMouseClicked(event -> {
            if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2) {
                // 获取选中的节点
                TreeItem<ConnectionServerNode> selectedItem = treeView.getSelectionModel().getSelectedItem();
                if (selectedItem != null&&selectedItem.getValue().isConnection()) {
                    connect(null);
                }
            }
        });
    }

    private boolean isLeafNode;
    private boolean isRoot;
    /**
     * 监听treeView选中事件,判断需要显示和隐藏的按钮/菜单
     * 将选中的节点,缓存到类
     */
    private void buttonIsShowAndSetSelectNode() {
        treeView.getSelectionModel().selectedItemProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue == null) {
                newValue = treeView.getRoot();
            }
            //叶子节点是连接,这位原子叶子节点
            isLeafNode = newValue.getValue().isConnection();
            //是否为根
            isRoot = newValue.getValue().isRoot();
            // 使用选择器获取一组按钮,原子叶子节点才能连接,否则是目录才能新建分组和新建连接
            buttonsHbox.lookupAll(".isLeafNode").forEach(node -> {
                Button button = (Button) node;
                updateButtonState(button, !isLeafNode);
//                button.setDisable(!isLeafNode);
            });
            buttonsHbox.lookupAll(".isNotLeafNode").forEach(node -> {
                Button button = (Button) node;
//                button.setDisable(isLeafNode);
                updateButtonState(button, isLeafNode);
            });
            buttonsHbox.lookupAll(".isNotRoot").forEach(node -> {
                Button button = (Button) node;
                updateButtonState(button, isRoot);
//                button.setDisable(isRoot);
            });
            // 右键菜单显示/隐藏
            ObservableList<MenuItem> items = contextMenu.getItems();
            items.forEach(menuItem -> {
                if (menuItem.getStyleClass().contains("isLeafNode")) {
                    //禁用/隐藏
//                    menuItem.setDisable(!isLeafNode);
                    menuItem.setVisible(isLeafNode);
                }
                if (menuItem.getStyleClass().contains("isNotLeafNode")) {
                    menuItem.setVisible(!isLeafNode);
                }
                if (menuItem.getStyleClass().contains("isNotRoot")) {
                    menuItem.setVisible(!isRoot);
                }
            });
            //连接按钮禁用否
            bottomConnectButton.setDisable(!isLeafNode);
            //设置选中id
            this.selectedNode = newValue.getValue();

        });
    }

    /**
     * 更新按钮状态
     * 用透明度，模拟禁用，让鼠标事件仍然有效
     * @param button 按钮
     * @param shouldDisable 是否禁用
     */
    private void updateButtonState(Button button, boolean shouldDisable) {
        if (shouldDisable) {
            // 视觉上表示禁用，但不真正禁用
            button.setStyle("-fx-opacity: 0.6;-fx-cursor: default;");
        } else {
            // 恢复正常状态
            button.setStyle("-fx-opacity: 1;-fx-cursor: default;");
        }
    }

    /**
     * 初始化树节点
     */
    private void initTreeView() {
        initTreeViewData();
        // 隐藏根节点
        treeView.setShowRoot(false);
        // 自动展开根节点
        GuiUtil.expandAllNodes(treeView.getRoot());
        //默认根节点为选中节点
        treeView.getSelectionModel().select(treeView.getRoot());
    }

    /**
     * 初始化树节点的数据
     */
    private void initTreeViewData() {
        TreeItem<ConnectionServerNode> rootItem = Applications.initConnectionTreeView();
        treeView.setRoot(rootItem);
    }





    /**
     * 新建连接
     * 每次打开新窗口,所以Stage不用缓存
     *
     * @param actionEvent 点击事件
     */
    @FXML
    public void newConnection(ActionEvent actionEvent)  {
        if(isLeafNode){
            log.warn("select is not group node,can not creat connection:{}",this.selectedNode.getName());
            return;
        }
        super.loadSubWindow(newConnection.getText(), "/fxml/NewConnectionView.fxml", root.getScene().getWindow(), ADD);
    }
    /**
     * 快速连接
     * 快速连接,新建之后直接打开连接
     */
    public void quickConnection()  {
        super.loadSubWindow(newConnection.getText(), "/fxml/NewConnectionView.fxml", root.getScene().getWindow(), QUICK);
    }

    /**
     * 新增树节点,并选中
     *
     * @param connectionServerNode 新增的节点
     */
    public void addConnectionOrGroupNodeAndSelect(ConnectionServerNode connectionServerNode) {
        TreeItem<ConnectionServerNode> connectionServerNodeTreeItem = new TreeItem<>(connectionServerNode);
        if(connectionServerNode.isConnection()){
            connectionServerNodeTreeItem.setGraphic(GuiUtil.creatConnectionIcon());
        }else {
            connectionServerNodeTreeItem.setGraphic(GuiUtil.creatGroupIcon());
        }
        if (connectionServerNode.getParentDataId().equals(Applications.ROOT_ID)) {
            treeView.getRoot().getChildren().add(connectionServerNodeTreeItem);
        } else {
            TreeItem<ConnectionServerNode> selectedItem = treeView.getSelectionModel().getSelectedItem();
            selectedItem.getChildren().add(connectionServerNodeTreeItem);
        }
        treeView.refresh();
        treeView.getSelectionModel().select(connectionServerNodeTreeItem);
    }

    @FXML
    public void newGroup(ActionEvent actionEvent)  {
        if(isLeafNode){
            log.warn("select is not group node,can not creat group:{}",this.selectedNode.getName());
            return;
        }
        super.loadSubWindow(newGroup.getText(), "/fxml/NewGroupView.fxml", root.getScene().getWindow(), ADD);
    }


    /**
     * 获取被选中节点的id
     *
     * @return 节点id
     */
    public String getSelectedDataId() {
        return this.selectedNode.getDataId();
    }

    /**
     * 编辑节点
     *
     * @param actionEvent 点击事件
     */
    @FXML
    public void edit(ActionEvent actionEvent) throws IOException {
        if(isRoot){
            log.warn("can not edit root node:{}",this.selectedNode.getName());
            return;
        }
        if (this.selectedNode.isConnection()) {
            NewConnectionController controller = super.loadSubWindow(edit.getText(), "/fxml/NewConnectionView.fxml", root.getScene().getWindow(), UPDATE);
            controller.editInfo(this.selectedNode);
        } else {
            NewGroupController controller = super.loadSubWindow(edit.getText(), "/fxml/NewGroupView.fxml", root.getScene().getWindow(), UPDATE);
            controller.editInfo(this.selectedNode);
        }


    }

    /**
     * 节点重新命名
     * 该名称不区分连接还是分组
     * 用分组的视图
     *
     * @param actionEvent 点击事件
     */
    @FXML
    public void rename(ActionEvent actionEvent) throws IOException {
        if(isRoot){
            log.warn("can not rename root node:{}",this.selectedNode.getName());
            return;
        }
        NewGroupController controller = super.loadSubWindow(rename.getText(), "/fxml/NewGroupView.fxml", root.getScene().getWindow(), BaseWindowController.RENAME);
        controller.editInfo(this.selectedNode);
    }

    /**
     * 删除节点,如果该节点有子节点将递归删除掉
     *
     * @param actionEvent 点击事件
     */
    @FXML
    public void delete(ActionEvent actionEvent) {
        if(isRoot){
            log.warn("can not delete root node:{}",this.selectedNode.getName());
            return;
        }
        String message ;
        if (this.selectedNode.isConnection()) {
            message = Main.RESOURCE_BUNDLE.getString(Constant.ALERT_MESSAGE_DEL_CONNECTION).formatted(this.selectedNode.getName());
        } else {
            if (treeView.getSelectionModel().getSelectedItem().getChildren().isEmpty()) {
                message = Main.RESOURCE_BUNDLE.getString(Constant.ALERT_MESSAGE_DEL_GROUP).formatted(this.selectedNode.getName());
            } else {
                message = Main.RESOURCE_BUNDLE.getString(Constant.ALERT_MESSAGE_DEL_ALL).formatted(this.selectedNode.getName());
            }
        }
        if (GuiUtil.alert(Alert.AlertType.CONFIRMATION, message,this.currentStage)) {
            Applications.deleteConnectionOrGroup(treeView.getSelectionModel().getSelectedItem());
            treeView.getSelectionModel().getSelectedItem().getParent().getChildren().remove(treeView.getSelectionModel().getSelectedItem());
            this.selectedNode = treeView.getRoot().getValue();
        }
    }

    /**
     * 节点名称修改
     *
     * @param name 新名称
     */
    public void updateNodeName(String name) {
        this.selectedNode.setName(name);
        treeView.refresh();
    }

    /**
     * 节点信息更新
     * 主要是针对连接而不是分组
     *
     * @param connectionServerNode 新的节点信息
     */
    public void updateNodeInfo(ConnectionServerNode connectionServerNode) {
        this.selectedNode.setName(connectionServerNode.getName());
        this.selectedNode.setHost(connectionServerNode.getHost());
        this.selectedNode.setPort(connectionServerNode.getPort());
        this.selectedNode.setAuth(connectionServerNode.getAuth());
        this.selectedNode.setUserName(connectionServerNode.getUserName());
        this.selectedNode.setCluster(connectionServerNode.isCluster());
        this.selectedNode.setSentinel(connectionServerNode.isSentinel());
        this.selectedNode.setMasterName(connectionServerNode.getMasterName());
        this.selectedNode.setMasterAuth(connectionServerNode.getMasterAuth());
        this.selectedNode.setSsl(connectionServerNode.isSsl());
        this.selectedNode.setCaCrt(connectionServerNode.getCaCrt());
        this.selectedNode.setRedisCrt(connectionServerNode.getRedisCrt());
        this.selectedNode.setRedisKey(connectionServerNode.getRedisKey());
        this.selectedNode.setRedisKeyPassword(connectionServerNode.getRedisKeyPassword());
        this.selectedNode.setSsh(connectionServerNode.isSsh());
        this.selectedNode.setSshHost(connectionServerNode.getSshHost());
        this.selectedNode.setSshPort(connectionServerNode.getSshPort());
        this.selectedNode.setSshUserName(connectionServerNode.getSshUserName());
        this.selectedNode.setSshPassword(connectionServerNode.getSshPassword());
        this.selectedNode.setSshPrivateKey(connectionServerNode.getSshPrivateKey());
        this.selectedNode.setSshPassphrase(connectionServerNode.getSshPassphrase());
        this.selectedNode.setConnectionTimeout(connectionServerNode.getConnectionTimeout());
        this.selectedNode.setSoTimeout(connectionServerNode.getSoTimeout());
        this.selectedNode.setKeySeparator(connectionServerNode.getKeySeparator());
        this.selectedNode.setKeySeparatorRegex(connectionServerNode.getKeySeparatorRegex());
        this.selectedNode.setTreeShow(connectionServerNode.isTreeShow());
        this.selectedNode.setEnableReport(connectionServerNode.isEnableReport());
        this.selectedNode.setEnableAutoSearch(connectionServerNode.isEnableAutoSearch());
        treeView.refresh();
    }

    /**
     * 连接
     * @param actionEvent 点击事件
     */
    @FXML
    public void connect(ActionEvent actionEvent) {
        if(!isLeafNode){
            log.warn("select is not connection node,can not connect:{}",this.selectedNode.getName());
            return;
        }
        try {
            RedisConfig redisConfig = new RedisConfig();
            redisConfig.setHost(this.selectedNode.getHost());
            redisConfig.setPort(this.selectedNode.getPort());
            redisConfig.setAuth(this.selectedNode.getAuth());
            redisConfig.setUserName(this.selectedNode.getUserName());
            redisConfig.setName(this.selectedNode.getName());
            redisConfig.setCluster(this.selectedNode.isCluster());
            redisConfig.setSentinel(this.selectedNode.isSentinel());
            redisConfig.setMasterName(this.selectedNode.getMasterName());
            redisConfig.setMasterAuth(this.selectedNode.getMasterAuth());
            redisConfig.setSsl(this.selectedNode.isSsl());
            redisConfig.setCaCrt(this.selectedNode.getCaCrt());
            redisConfig.setRedisCrt(this.selectedNode.getRedisCrt());
            redisConfig.setRedisKey(this.selectedNode.getRedisKey());
            redisConfig.setRedisKeyPassword(this.selectedNode.getRedisKeyPassword());
            redisConfig.setSsh(this.selectedNode.isSsh());
            redisConfig.setSshHost(this.selectedNode.getSshHost());
            redisConfig.setSshPort(this.selectedNode.getSshPort());
            redisConfig.setSshUserName(this.selectedNode.getSshUserName());
            redisConfig.setSshPassword(this.selectedNode.getSshPassword());
            redisConfig.setSshPrivateKey(this.selectedNode.getSshPrivateKey());
            redisConfig.setSshPassphrase(this.selectedNode.getSshPassphrase());
            redisConfig.setConnectionTimeout(this.selectedNode.getConnectionTimeout());
            redisConfig.setSoTimeout(this.selectedNode.getSoTimeout());
            redisConfig.setKeySeparator(this.selectedNode.getKeySeparator());
            redisConfig.setKeySeparatorRegex(this.selectedNode.getKeySeparatorRegex());
            redisConfig.setTreeShow(this.selectedNode.isTreeShow());
            redisConfig.setEnableReport(this.selectedNode.isEnableReport());
            redisConfig.setEnableAutoSearch(this.selectedNode.isEnableAutoSearch());
            redisConfig.setId(this.selectedNode.getId());
            doConnect(redisConfig);
        }catch (Exception e){
            log.error("connect Exception", e);
            throw new RedisException(e.getMessage());
        }

    }

    private void doConnect(RedisConfig redisConfig) throws IOException {
        RedisContext redisContext = RedisFactorySingleton.getInstance().createRedisContext(redisConfig);
        Message message = redisContext.useRedisClient().testConnect();
        if (!message.isSuccess()) {
            //测试失败，及时释放连接，避免每次连接失败都泄漏一个客户端
            redisContext.close();
            GuiUtil.alert(Alert.AlertType.WARNING, message.getMessage());
            return;
        }
        super.currentStage.close();
        super.parentController.newRedisTab(redisContext,this.selectedNode.getName());
    }

    public void cancelSelect(ActionEvent actionEvent) {
        treeView.getSelectionModel().clearSelection();
        treeView.getSelectionModel().select(treeView.getRoot());
    }
}
