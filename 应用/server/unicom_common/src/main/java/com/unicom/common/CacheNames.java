/**
 * Copyright (c) 2018-2028, Chill Zhuang 庄骞 (smallchill@163.com).
 * <p>
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 * <p>
 * http://www.apache.org/licenses/LICENSE-2.0
 * <p>
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.unicom.common;

/**
 * 缓存名
 *
 * @author zhangxn
 */
public interface CacheNames {

	String DICT_VALUE = "dict:value";
	String DICT_LIST = "dict:list";

	String CAPTCHA_KEY = "blade:auth::captcha:";

	String TELEPHONE_KEY = "blade:auth::telephone:";

	String TELEPHONE_PASSWORD_KEY = "blade:auth::telephone:password:";

	String TELEPHONE_MEMORY = "telephone:memory:";

	String TELEPHONE_PASSWORD_MEMORY = "telephone:code:memory:";

	String TELEPHONE_UPDATE_MEMORY="telephone:update:memory:";

	String TELEPHONE_UPDATE_KEY="telephone:update:key:";

	String TELEPHONE_UPDATE_PHONE_MEMORY="telephone:update:phone:memory:";

	String TELEPHONE_UPDATE_PHONE_KEY="telephone:update:phone:key:";

}
