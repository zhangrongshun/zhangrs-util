package io.github.zhangrongshun.util.codec.exception;

/**
 * BaseN 解码失败异常。
 */
public class BaseNDecoderException extends Exception {

    /**
     * @param message 异常信息
     */
    public BaseNDecoderException(String message) {
        super(message);
    }

    /**
     * @param message 异常信息
     * @param cause   原因
     */
    public BaseNDecoderException(String message, Throwable cause) {
        super(message, cause);
    }
}
