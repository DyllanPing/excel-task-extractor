# API 接口自动化测试参考

## 认证方式

本项目使用 `authToken` 请求头鉴权，不使用 Cookie/JSESSIONID。

```
authToken: <base64_token_string>
```

获取方式：浏览器登录后，F12 → Network → 任意请求的 Request Headers 中提取 `authToken` 值。

## HTTP 工具封装

```python
import requests, json

BASE = "http://localhost:9900"  # 服务地址

def api_get(path, token=None):
    h = {"Accept": "application/json", "authToken": token} if token else {"Accept": "application/json"}
    r = requests.get(f"{BASE}{path}", headers=h, timeout=15)
    return r.status_code, r.text

def api_post(path, token=None, body=None):
    h = {"Accept": "application/json", "Content-Type": "application/json", "authToken": token} if token else {"Accept": "application/json", "Content-Type": "application/json"}
    r = requests.post(f"{BASE}{path}", headers=h, json=body, timeout=15)
    return r.status_code, r.text
```

## 响应判断

```python
def is_json_success(body):
    try:
        d = json.loads(body)
        return d.get("code") == 200 or d.get("success") == True
    except:
        return body.strip() == "true"

def is_blocked_by_permission(body):
    try:
        d = json.loads(body)
        return d.get("code") == 500 and ("无权限" in d.get("message","") or "权限" in d.get("message",""))
    except:
        return False

def is_shiro_unauthenticated(body):
    try:
        d = json.loads(body)
        return d.get("success") == False and d.get("timestamp") == 0
    except:
        return False
```

## 鉴权结果码模式

| 场景 | HTTP Status | body 特征 | 原因 |
|---|---|---|---|
| Shiro 未认证 | 200 | `{"success":false,"timestamp":0}` | 无 token / token 过期 |
| 业务无权限 | 200 | `{"code":500,"message":"无权限访问该分组"}` | `checkGroupAccess()` 拦截 |
| 权限不足 | 200 | `{"code":500,"message":"权限不足"}` | Shiro 认证通过但无业务权限 |
| 服务端错误 | 500 | HTML 页面 | 接口路径/参数错误 |
| 正常成功 | 200 | `{"code":200,"data":...}` | 权限校验通过 |

## 测试模式

```python
# 模式1：验证无权限拦截
status, body = api_get("/groupCameraRelation/group?groupId=127", TOKEN_B)
assert is_blocked_by_permission(body), f"预期拦截，实际: {body}"

# 模式2：验证正常访问
status, body = api_get("/groupCameraRelation/group?groupId=139", TOKEN_A)
resp = json.loads(body)
assert resp.get("code") == 200 and resp.get("data") is not None

# 模式3：验证 Shiro 未认证
status, body = api_get("/groupCameraRelation/group?groupId=127", token=None)
assert is_shiro_unauthenticated(body), f"预期 Shiro 拦截，实际: {body}"
```

## 项目接口路径规范

本项目接口前缀：
- 本地开发：`http://localhost:9900`
- 线上：`http://116.162.100.247:8091`

注意：不同环境接口前缀可能不同，需确认服务实际端口。

## 调用示例

```python
import requests, json

BASE = "http://localhost:9900"
TOKEN = "从浏览器获取的authToken"

h = {"Accept": "application/json", "authToken": TOKEN}
r = requests.get(f"{BASE}/groupCameraRelation/group?groupId=139", headers=h, timeout=15)
print(json.loads(r.text))
```
