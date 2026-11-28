package org.example.ainovelplatform.common;

import lombok.Data;

@Data
public class Result<T> {
    // 业务码
    private Integer code;
    // 提示消息
    private String msg;
    // 返回数据，泛型T适配不同类型（对象、List、String）
    private T data;



    public static <T> Result<T> success(T data) {
        Result<T> r = new Result<>();
        r.setCode(200);
        r.setMsg("success");
        r.setData(data);
        return r;
    }

    public static <T> Result<T> success() {
        return success(null);
    }

    public static <T> Result<T> error(Integer code, String msg) {
        Result<T> r = new Result<>();
        r.setCode(code);
        r.setMsg(msg);
        r.setData(null);
        return r;
    }

    public static <T> Result<T> error(ErrorCode errorCode) {
        return error(errorCode.getCode(), errorCode.getMsg());
    }

    public static <T> Result<T> error(String msg) {
        return error(ErrorCode.INTERNAL_ERROR.getCode(), msg);
    }
}