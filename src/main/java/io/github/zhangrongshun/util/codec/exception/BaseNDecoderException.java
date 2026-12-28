package io.github.zhangrongshun.util.codec.exception;

/**
 * BaseN 解码失败异常。
 */
public class BaseNDecoderException extends Exception {

    /**
     * 以指定信息构造异常。
     *
     * @param message 异常信息
     */
    public BaseNDecoderException(String message) {
        super(message);
    }

    /**
     * 以指定信息与原因构造异常。
     *
     * @param message 异常信息
     * @param cause   原因
     */
    public BaseNDecoderException(String message, Throwable cause) {
        super(message, cause);
    }
}
