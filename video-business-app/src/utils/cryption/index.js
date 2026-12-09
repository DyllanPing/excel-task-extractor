/**
 * 加密模块
 */
import CryptoJS from "crypto-js";

import JSEncrypt from "jsencrypt";

const secretKey = "191d4744c55dc749e3e22ad61c9c8c6b";

// 公钥
const publicKey =
  "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEAwf8dB8r4iBZI7NCzf6J+nQOCqEOxxJwktGHtuLBEV/qTO99SiWCA7mgVvyIR2b4OQ1WoZcTLXrBO3ne6axEbL/TSLjZY3C3ARC/pJKoylVWXa2DU0VcELQHdRZJB/HPyn0iJL/dlcUHR5HdudpFSOIfIYnEUpwzXCxld6YMZyX6bsKZ82eJSZSUaN77z9kUQAW8f+poAxlIb50o/pr9pFVIdUewsJFAKcH1OGRes8d3m2Lfe5ome8ustuce0pfRzJZVXD2u7Hx32LprPhlYoc5nizfKxpYRrrpNAbIP+XV4yYmEkHalZFSSgajqK4H3BzzSHSZS68NYVbTgg6XBd1QIDAQAB";
// 私钥
const privateKey =
  "MIIEvQIBADANBgkqhkiG9w0BAQEFAASCBKcwggSjAgEAAoIBAQCkJU4PVSmFYOzLQw2vYPJgapUhtjJqDaol280s2W7y03xTVA7vaptTXH1az/POJ3Ap77HzWkS4irIWjHoxiHGb7+JG9y++FT4v0+7Re6upPboU36W/ZFMo9Sauu9phcQwLYU+yAaZCFRJvyqp36C9r5xAGlFAvPU20+HnMQ9N0WZZKeYzJFFO9u7y7lwCUeopF1qTbKRrt6JCgBL/i4DahJiyMDJvftNgM/D4oCsJBuJJGToVA6OfIkjUClhP+RZZeAwH+73zHxDaRrLhWJMIAr2nQhzarwB6OzCBkCfy/rlghFcZLLWXzCXr8k4UKOXDaQ/+mDhQDNNCKNlUGFSazAgMBAAECggEAcKkeE437Co2E2Nmz6dxbXuuoYdQAdCPe1U8wWoj+CnI3EaZO/eooo6WGcC7sgmE1LcNTWtho9FRVeP5/28FvYHzbzKNZxFgmL4OBlYwRPP6d2jfKNjuwjBr+qs1KTLjfcGwg2+cf6pk15z6tk9Drw1569FkVU+b6j6w/RICFAIRkeFB7umEPPLLkexBDI1zi+rSD4zo9TEIZSQ3VbJwdQls7akrq7nvBhr0mA7w41kFeVGsCLogCMG/WNH29FH98bAihczEdeabD315OJ7jzz2qdCXe0vjPJkokMdGDfP2ixBxRFwE3aOw/QUjLS1G8Tjs6w+bJ3UvVTYwdydTYQwQKBgQDraZZEgPgpa4Ih0wlKZEKdEmxtsHOUptjVTO5Swi+2foHU//tjEKy2P42HiIPHjckliY/ewuWPYhW5R5vlg85+4Yzb72NoVFN5mqvBLXIvZj5tDNq/OABapOCHhHPyRsQ8k4nBWrvLI+A3T+lu2TVduUSQDQQYYNX/sK4xWv8T4QKBgQCygDLf9JSD+7GiKMxfJGXDJP78+Y7wtSVWpoKHlvUGQO2f1b6uCSFYKycfv2cgqTwFQPULWDRpWicwocVXIUMqM65UkiumBi12zrsuemmaAWxBXGx6bGvfCV9eliBxoY5sk1DzSYmaE1ZAeF86nUDhaocid5sX/GFRafvBUaxNEwKBgQDJXQW2DwM2mskzGYrm4R/Br1Kj+LzEuHrc6PMqQwQA+/EeOt/S+x5gvbfX6MOf2/3kZ+hySQ+HOAUQ+Nm21qm5CkEsl3XWddr5N34WvULgnHplWQt7aPGUl1efU4LCCBovHpxEkdH0jvlpFqe7s3vccW7eMOQB3kLudThq60UowQKBgAdlDjZ+8GQjWjGIlSbf4CNcdf/O6uAH8RsM3N13IIF40R9NAJA/KpV3fDBxgnk06ZqiHUSyC8HNjVATc5RveVPXPkKcp5hCK0H/wHtlcNiDdJOkm43azgE4Zy4I9CEg+0B+Pd1GT6AFaw5SrkdEWnq8KgsAf3lX6EQyKs7Qbl3nAoGAFcicktSZFpumFAndhCyAl++LuD1G55YskDczG6NaAwEuErmo3NmDgskHT5/rQR+OzlVZGmeRD7mXjwrTqsWwuOS5hMppWiTr1qMVsIHAnOlYQgj+MdspO349j2MVpHgUiQkGpkHl/Sv4VP1sMJbkRmyRSBGDfEj7+wqJMyxTYVQ=";

/**
 * RSA公钥加密
 * @param text  要加密的字符串
 * @returns {string|false|string}
 */
function getRsaString(text) {
  let encryptor = new JSEncrypt();
  if (!text) return "";
  encryptor.setPublicKey(publicKey);
  return encryptor.encrypt(text);
}

/**
 * RSA私钥解密
 * @param text 要解密的字符串
 * @returns {string|false|string}
 */
function getDRsaString(text) {
  let encryptor = new JSEncrypt();
  if (!text) return "";
  encryptor.setPrivateKey(privateKey);
  return encryptor.decrypt(text);
}

/**
 * md5加密
 * @param text 要加密的字符串
 * @returns {*}
 */
function getMd5String(text) {
  return CryptoJS.MD5(text).toString();
}
/**
 * 加密
 * @param data
 * @param key
 * @return {string} 返回的是utf8格式的密文
 */
function getAesString(data, key) {
  const encrypted = CryptoJS.AES.encrypt(data, CryptoJS.enc.Utf8.parse(key), {
    mode: CryptoJS.mode.ECB,
    padding: CryptoJS.pad.Pkcs7,
  });
  return encrypted.toString();
}

/**
 * 解密
 * @param data
 * @param decryptKey
 * @return {*}
 */
function getDAesString(data, decryptKey) {
  // 解密
  const decrypted = CryptoJS.AES.decrypt(data, CryptoJS.enc.Utf8.parse(decryptKey), {
    mode: CryptoJS.mode.ECB,
    padding: CryptoJS.pad.Pkcs7,
  });
  return CryptoJS.enc.Utf8.stringify(decrypted).toString();
}

// AES 对称秘钥加密
const aes = {
  en: (data, key = secretKey) => getAesString(data, key),
  de: (data, key = secretKey) => getDAesString(data, key),
};

// BASE64
const base64 = {
  en: (data) => CryptoJS.enc.Base64.stringify(CryptoJS.enc.Utf8.parse(data)),
  de: (data) => CryptoJS.enc.Base64.parse(data).toString(CryptoJS.enc.Utf8),
};

// RSA
const rsa = {
  en: (data) => getRsaString(data),
  de: (data) => getDRsaString(data),
};

const md5 = getMd5String;

export { aes, base64, rsa, md5 };
