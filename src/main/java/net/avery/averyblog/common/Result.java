package net.avery.averyblog.common;
//响应结果类
import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class Result <T>{

    private Integer code;//状态码

    private String msg;//响应消息

    private T data;//响应数据

    public static <T> Result<T> success(T data){
        return new Result<>(200,"success",data);
    }

    public static <T> Result<T> success(){
        return new Result<>(200,"success",null);
    }

    public static <T> Result<T> success(String msg){
        return new Result<>(200,msg,null);
    }

    public static <T> Result<T> fail(String msg){
        return new Result<>(400,msg,null);
    }

    public static <T> Result<T> fail(Integer code, String msg){
        return new Result<>(code,msg,null);
    }
}