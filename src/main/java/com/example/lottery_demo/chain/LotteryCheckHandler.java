package com.example.lottery_demo.chain;

import com.example.lottery_demo.dto.LotteryRequest;
import com.example.lottery_demo.dto.LotteryResponse;

/**
 * 抽奖检查处理器抽象类
 * 实现责任链模式的核心抽象
 */
public abstract class LotteryCheckHandler {

    /**
     * 下一个处理器
     */
    protected LotteryCheckHandler nextHandler;

    /**
     * 设置下一个处理器
     * @param nextHandler 下一个处理器
     * @return 当前处理器（支持链式调用）
     */
    public LotteryCheckHandler setNext(LotteryCheckHandler nextHandler) {
        this.nextHandler = nextHandler;
        return nextHandler;
    }

    /**
     * 处理抽奖检查请求
     * @param context 抽奖上下文
     * @return 检查结果，null表示通过检查，非null表示检查失败
     */
    public LotteryResponse handle(LotteryCheckContext context) {
        // 执行当前处理器的检查逻辑
        LotteryResponse result = doCheck(context);

        // 如果当前检查失败，直接返回失败结果
        if (result != null) {
            return result;
        }

        // 如果当前检查通过且存在下一个处理器，继续执行
        if (nextHandler != null) {
            return nextHandler.handle(context);
        }

        // 所有检查都通过
        return null;
    }

    /**
     * 具体的检查逻辑，由子类实现
     * @param context 抽奖上下文
     * @return 检查结果，null表示通过检查，非null表示检查失败
     */
    protected abstract LotteryResponse doCheck(LotteryCheckContext context);

    /**
     * 获取处理器名称，用于日志记录
     * @return 处理器名称
     */
    protected abstract String getHandlerName();
}