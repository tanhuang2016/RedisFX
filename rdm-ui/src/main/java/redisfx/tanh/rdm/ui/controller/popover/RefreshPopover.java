package redisfx.tanh.rdm.ui.controller.popover;

import atlantafx.base.controls.ToggleSwitch;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.Initializable;
import javafx.scene.control.TextField;
import javafx.util.Duration;
import redisfx.tanh.rdm.ui.controller.base.BaseController;
import redisfx.tanh.rdm.ui.util.GuiUtil;

import java.net.URL;
import java.util.ResourceBundle;

public  class RefreshPopover extends BaseController<RefreshPopover.IRefreshPopover> implements Initializable {
    public ToggleSwitch autoRefreshToggleSwitch;
    public TextField rate;
    private Timeline refreshTimeline;
    private int rateValue = DEFAULT_RATE_SECONDS;
    private static final int DEFAULT_RATE_SECONDS = 5;


    @Override
    public void initialize(URL url, ResourceBundle resourceBundle) {
        GuiUtil.filterIntegerInput(rate);
        autoRefreshToggleSwitch.selectedProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue) {
                startAutoRefresh();
            } else {
                stopAutoRefresh();
            }
        });
        // 监听光标离开输入框事件（失去焦点）
        rate.focusedProperty().addListener((observable, oldValue, newValue) -> {
            // 如果 newValue 为 false，表示光标离开了输入框
            if (!newValue) {
                // 如果自动刷新正在运行，重启它以应用新的时间间隔
                if (autoRefreshToggleSwitch.isSelected() && rateValue != parseRate()) {
                    stopAutoRefresh();
                    startAutoRefresh();
                }
            }
        });

    }

    /**
     * 停止自动刷新
     */
    private void stopAutoRefresh() {
        if (refreshTimeline != null) {
            refreshTimeline.stop();
        }
        this.parentController.setUpdateRefreshState(false,rateValue);
    }

    /**
     * 启动自动刷新
     */
    private void startAutoRefresh() {
        rateValue = parseRate();
        //把合法的间隔回填到输入框，避免空值/0导致0秒无限刷新
        rate.setText(String.valueOf(rateValue));
        // 创建时间线，每5秒执行一次
        refreshTimeline = new Timeline(
                new KeyFrame(Duration.seconds(rateValue), event -> refresh())
        );
        refreshTimeline.setCycleCount(Timeline.INDEFINITE);
        refreshTimeline.play();
        this.parentController.setUpdateRefreshState(true,rateValue);
        //立马调一次刷新
        refresh();
    }

    /**
     * 解析刷新间隔，非法或小于等于0时使用默认值
     * @return 刷新间隔(秒)
     */
    private int parseRate() {
        try {
            int value = Integer.parseInt(rate.getText().trim());
            return value > 0 ? value : DEFAULT_RATE_SECONDS;
        } catch (NumberFormatException e) {
            return DEFAULT_RATE_SECONDS;
        }
    }

    /**
     * 刷新
     */
    private void refresh() {
        this.parentController.refresh();
    }

    public void initAutoRefreshState(boolean b) {
        autoRefreshToggleSwitch.setSelected(b);
    }

    @Override
    public void close() {
        if(refreshTimeline!=null){
            refreshTimeline.stop();
            refreshTimeline=null;
        }
        //从父控制器的children中移除自己
        super.close();
    }

    public static interface   IRefreshPopover{

        /**
         * 更新刷新状态，和频率
         * @param isAutoRefresh 是否自动刷新
         * @param rateValue 刷新频率
         */
        void  setUpdateRefreshState(boolean isAutoRefresh,int rateValue);

        /**
         * 触发刷新
         */
        void refresh();
    }
}
