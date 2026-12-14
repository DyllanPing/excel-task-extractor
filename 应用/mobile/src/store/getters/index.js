const getters = {
  username: (state) => state.user.username,
  profilePic: (state) => state.user.profilePic,
  dict: (state) => state.user.dict,
  permissionList: (state) => state.user.permissionList,
  isYunwangxiaowei: (state) => state.user.isYunwangxiaowei,
};
export default getters;
