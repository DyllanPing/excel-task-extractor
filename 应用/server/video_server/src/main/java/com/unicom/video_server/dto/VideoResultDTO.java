package com.unicom.video_server.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@NoArgsConstructor
@Getter
@Setter
@JsonIgnoreProperties(ignoreUnknown = true)
public class VideoResultDTO {

	@JsonProperty("code")
	private Integer code;
	@JsonProperty("data")
	private DataDTO data;
	@JsonProperty("msg")
	private String msg;

	@NoArgsConstructor
	@Setter
	@Getter
	public static class DataDTO {
		@JsonProperty("app")
		private String app;
		@JsonProperty("endTime")
		private String endTime;
		@JsonProperty("flv")
		private String flv;
		@JsonProperty("fmp4")
		private String fmp4;
		@JsonProperty("hls")
		private String hls;
		@JsonProperty("https_flv")
		private String httpsFlv;
		@JsonProperty("https_fmp4")
		private String httpsFmp4;
		@JsonProperty("https_hls")
		private String httpsHls;
		@JsonProperty("https_ts")
		private String httpsTs;
		@JsonProperty("ip")
		private String ip;
		@JsonProperty("mediaServerId")
		private String mediaServerId;
		@JsonProperty("progress")
		private Integer progress;
		@JsonProperty("rtc")
		private String rtc;
		@JsonProperty("rtcs")
		private String rtcs;
		@JsonProperty("rtmp")
		private String rtmp;
		@JsonProperty("rtmps")
		private String rtmps;
		@JsonProperty("rtsp")
		private String rtsp;
		@JsonProperty("rtsps")
		private String rtsps;
		@JsonProperty("startTime")
		private String startTime;
		@JsonProperty("stream")
		private String stream;
		@JsonProperty("tracks")
		private List<TracksDTO> tracks;
		@JsonProperty("ts")
		private String ts;
		@JsonProperty("ws_flv")
		private String wsFlv;
		@JsonProperty("ws_fmp4")
		private String wsFmp4;
		@JsonProperty("ws_hls")
		private String wsHls;
		@JsonProperty("ws_ts")
		private String wsTs;
		@JsonProperty("wss_flv")
		private String wssFlv;
		@JsonProperty("wss_fmp4")
		private String wssFmp4;
		@JsonProperty("wss_hls")
		private String wssHls;
		@JsonProperty("wss_ts")
		private String wssTs;

		@NoArgsConstructor
		@Setter
		@Getter
		public static class TracksDTO {
			@JsonProperty("channels")
			private Integer channels;
			@JsonProperty("codecId")
			private Integer codecId;
			@JsonProperty("codecIdName")
			private String codecIdName;
			@JsonProperty("codecType")
			private Integer codecType;
			@JsonProperty("fps")
			private Integer fps;
			@JsonProperty("height")
			private Integer height;
			@JsonProperty("ready")
			private Boolean ready;
			@JsonProperty("sampleBit")
			private Integer sampleBit;
			@JsonProperty("sampleRate")
			private Integer sampleRate;
			@JsonProperty("width")
			private Integer width;
		}
	}
}
