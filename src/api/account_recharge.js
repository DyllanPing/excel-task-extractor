import {
  request
} from "@/utils/request";

export function getSms(params) {
  return request({
    url: "/getSms/",
    method: "POST",
    params,
  });
};
export function getDelete(data) {
  return request({
    method: "post",
    url: "/user/delete/",
    data
  })
}
export function getAdd(data) {
  return request({
    method: "post",
    url: "/user/add/",
    data
  })
}
export function getEdit(data) {
  return request({
    method: "post",
    url: "/user/edit/",
    data
  })
}

export function getRole(params) {
  return request({
    url: "/role/",
    method: "POST",
    params,
  });
};