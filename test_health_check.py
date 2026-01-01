import requests
import time

def test_health():
    print("测试应用程序健康状态...")
    try:
        response = requests.get("http://localhost:8081/", timeout=5)
        print(f"应用程序响应状态码: {response.status_code}")
        return True
    except Exception as e:
        print(f"应用程序不可用: {e}")
        return False

def test_captcha():
    print("测试验证码功能...")
    try:
        response = requests.get("http://localhost:8081/api/v1/auth/captcha", timeout=5)
        print(f"验证码请求状态码: {response.status_code}")
        if response.status_code == 200:
            response_data = response.json()
            print(f"响应数据: {response_data}")
            # 检查响应结构是否正确
            if response_data.get('code') == 200 and 'data' in response_data:
                data = response_data['data']
                captcha_key = data.get('captchaKey')
                captcha_image = data.get('captchaImage', '')
                print(f"验证码Key: {captcha_key}")
                print(f"验证码图片长度: {len(captcha_image)} 字符")
                return captcha_key is not None and len(captcha_image) > 0
            else:
                print(f"验证码响应结构错误: {response_data}")
                return False
        else:
            print(f"验证码请求失败，响应内容: {response.text}")
            return False
    except Exception as e:
        print(f"验证码请求错误: {e}")
        return False

if __name__ == "__main__":
    print("=== 健康检查开始 ===")
    health_ok = test_health()
    print()
    captcha_ok = test_captcha()
    print()
    if health_ok and captcha_ok:
        print("✅ 所有测试通过！应用程序运行正常。")
    else:
        print("❌ 测试失败！请检查应用程序配置。")
