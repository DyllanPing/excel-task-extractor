import { STATIC } from "@/utils/constant";

const getters = {
  isAdmin: (state) => state.user.username === STATIC.ADMIN,
  routes: (state) => state.route.routes,
  username: (state) => state.user.username,
  dict: (state) => state.user.dict,
  permissionList: (state) => state.user.permissionList,
  allUserMonitors:(state) => state.user.allUserMonitors,
  // isCityAccount: (state) => STATIC.CITY_ACCOUNT.includes(state.user.username),
  isCityAccount:(state) => state.user.isCityAccount,  
  regionId: (state) => state.user.regionId,
};
export default getters;
