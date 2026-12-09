// ===================== 通知公告模块 V2.1.0 =====================
// 支持轮播与弹窗分开控制
// 依赖：mock-data.js (MockData.announcements, MockData.announcementConfig)

const AnnouncementModule = {
  carouselTimer: null,
  currentIndex: 0,

  // ===================== 数据获取 =====================

  // 获取所有启用的通知公告（按sort降序）
  getAllAnnouncements() {
    return [...(MockData.announcements || [])].sort((a, b) => b.sort - a.sort);
  },

  // 获取启用轮播的公告（受全局开关 + 单条开关双重控制）
  getCarouselAnnouncements() {
    const config = MockData.announcementConfig || {};
    if (!config.carouselEnabled) return [];
    return this.getAllAnnouncements().filter(a => a.carouselEnabled);
  },

  // 获取启用弹窗的公告（受全局开关 + 单条开关双重控制）
  getPopupAnnouncements() {
    const config = MockData.announcementConfig || {};
    if (!config.popupEnabled) return [];
    return this.getAllAnnouncements().filter(a => a.popupEnabled);
  },

  // 根据ID获取公告详情
  getAnnouncementById(id) {
    return (MockData.announcements || []).find(a => a.id === id);
  },

  // ===================== 轮播渲染 =====================

  /**
   * 渲染轮播公告（APP端样式）
   * @param {string} containerId 容器元素ID
   */
  renderCarousel(containerId) {
    const container = document.getElementById(containerId);
    if (!container) return;

    const list = this.getCarouselAnnouncements();
    if (list.length === 0) {
      container.style.display = 'none';
      return;
    }

    container.style.display = 'block';

    const typeColorMap = {
      release: '#165DFF',
      system: '#409eff',
      activity: '#52c41a'
    };

    const slidesHtml = list.map((item, idx) => {
      const color = typeColorMap[item.type] || '#ff6b35';
      return `
        <div class="announce-slide ${idx === 0 ? 'active' : ''}" data-id="${item.id}" onclick="AnnouncementModule.showDetail('${item.id}')">
          <span class="announce-tag" style="background:${color}">${item.typeLabel}</span>
          <span class="announce-title">${this.escapeHtml(item.title)}</span>
        </div>
      `;
    }).join('');

    const dotsHtml = list.length > 1 ? list.map((_, idx) => `
      <span class="announce-dot ${idx === 0 ? 'active' : ''}" onclick="AnnouncementModule.goToSlide(${idx})"></span>
    `).join('') : '';

    container.innerHTML = `
      <div class="announcement-carousel">
        <div class="announce-icon">📢</div>
        <div class="announce-slides">${slidesHtml}</div>
        ${list.length > 1 ? `<div class="announce-dots">${dotsHtml}</div>` : ''}
      </div>
    `;

    this.carouselList = list;
    this.currentIndex = 0;

    // 启动自动轮播
    if (list.length > 1) {
      this.startAutoPlay();
    }
  },

  /**
   * 渲染轮播公告（PC端样式，横向卡片）
   * @param {string} containerId 容器元素ID
   */
  renderCarouselPC(containerId) {
    const container = document.getElementById(containerId);
    if (!container) return;

    const list = this.getCarouselAnnouncements();
    if (list.length === 0) {
      container.style.display = 'none';
      return;
    }

    container.style.display = 'block';

    const typeColorMap = {
      release: '#165DFF',
      system: '#409eff',
      activity: '#52c41a'
    };

    container.innerHTML = `
      <div class="pc-announcement-bar">
        <span class="pc-announce-icon">📢</span>
        <span class="pc-announce-label">通知公告</span>
        <div class="pc-announce-slides">
          ${list.map((item, idx) => {
            const color = typeColorMap[item.type] || '#ff6b35';
            return `<div class="pc-announce-slide ${idx === 0 ? 'active' : ''}" data-id="${item.id}" onclick="AnnouncementModule.showDetail('${item.id}')">
              <span class="pc-announce-tag" style="background:${color}">${item.typeLabel}</span>
              <span class="pc-announce-title">${this.escapeHtml(item.title)}</span>
              <span class="pc-announce-time">${(item.publishTime || '').slice(0, 10)}</span>
            </div>`;
          }).join('')}
        </div>
        <span class="pc-announce-more" onclick="AnnouncementModule.showList()">查看全部 ›</span>
      </div>
    `;

    this.carouselList = list;
    this.currentIndex = 0;
    if (list.length > 1) {
      this.startAutoPlay('pc');
    }
  },

  // ===================== 轮播控制 =====================

  startAutoPlay(mode = 'app') {
    this.stopAutoPlay();
    const config = MockData.announcementConfig || {};
    const interval = config.carouselInterval || 4000;
    this.carouselTimer = setInterval(() => {
      this.nextSlide(mode);
    }, interval);
  },

  stopAutoPlay() {
    if (this.carouselTimer) {
      clearInterval(this.carouselTimer);
      this.carouselTimer = null;
    }
  },

  nextSlide(mode = 'app') {
    const list = this.carouselList || [];
    if (list.length === 0) return;
    this.currentIndex = (this.currentIndex + 1) % list.length;
    this.goToSlide(this.currentIndex, mode);
  },

  goToSlide(index, mode = 'app') {
    const list = this.carouselList || [];
    if (index < 0 || index >= list.length) return;
    this.currentIndex = index;

    if (mode === 'pc') {
      const slides = document.querySelectorAll('.pc-announce-slide');
      slides.forEach((s, i) => s.classList.toggle('active', i === index));
    } else {
      const slides = document.querySelectorAll('.announce-slide');
      const dots = document.querySelectorAll('.announce-dot');
      slides.forEach((s, i) => s.classList.toggle('active', i === index));
      dots.forEach((d, i) => d.classList.toggle('active', i === index));
    }
  },

  // ===================== 弹窗控制 =====================

  /**
   * 显示弹窗公告（首页进入时调用）
   * 弹窗与轮播独立控制：仅展示 popupEnabled=true 的公告
   * 支持每个会话仅弹出一次
   */
  showPopup() {
    const config = MockData.announcementConfig || {};
    if (!config.popupEnabled) return;

    // 会话级去重
    if (config.popupOncePerSession && sessionStorage.getItem('announcement_popup_showed')) {
      return;
    }

    const list = this.getPopupAnnouncements();
    if (list.length === 0) return;

    // 标记已弹出
    if (config.popupOncePerSession) {
      sessionStorage.setItem('announcement_popup_showed', '1');
    }

    // 弹窗优先展示sort最高的
    const item = list[0];
    this.renderPopup(item);
  },

  renderPopup(item) {
    // 移除已有弹窗
    const existing = document.getElementById('announcementPopupOverlay');
    if (existing) existing.remove();

    const typeColorMap = {
      release: '#165DFF',
      system: '#409eff',
      activity: '#52c41a'
    };
    const color = typeColorMap[item.type] || '#ff6b35';

    const overlay = document.createElement('div');
    overlay.id = 'announcementPopupOverlay';
    overlay.className = 'announcement-popup-overlay';
    overlay.onclick = (e) => { if (e.target === overlay) this.closePopup(); };

    overlay.innerHTML = `
      <div class="announcement-popup">
        <div class="popup-header" style="background:${color}">
          <span class="popup-type">${item.typeLabel}</span>
          <span class="popup-title">${this.escapeHtml(item.title)}</span>
          <span class="popup-close" onclick="AnnouncementModule.closePopup()">×</span>
        </div>
        <div class="popup-body">
          <div class="popup-time">发布时间：${item.publishTime || ''}</div>
          <div class="popup-content">${this.escapeHtml(item.content || '').replace(/\n/g, '<br>')}</div>
        </div>
        <div class="popup-footer">
          <button class="popup-btn-primary" onclick="AnnouncementModule.closePopup()">我知道了</button>
        </div>
      </div>
    `;

    document.body.appendChild(overlay);
    // 触发动画
    requestAnimationFrame(() => overlay.classList.add('active'));
  },

  closePopup() {
    const overlay = document.getElementById('announcementPopupOverlay');
    if (overlay) {
      overlay.classList.remove('active');
      setTimeout(() => overlay.remove(), 250);
    }
  },

  // ===================== 详情弹窗 =====================

  showDetail(id) {
    const item = this.getAnnouncementById(id);
    if (!item) return;

    const typeColorMap = {
      release: '#165DFF',
      system: '#409eff',
      activity: '#52c41a'
    };
    const color = typeColorMap[item.type] || '#ff6b35';

    const existing = document.getElementById('announcementDetailOverlay');
    if (existing) existing.remove();

    const overlay = document.createElement('div');
    overlay.id = 'announcementDetailOverlay';
    overlay.className = 'announcement-popup-overlay';
    overlay.onclick = (e) => { if (e.target === overlay) this.closeDetail(); };

    overlay.innerHTML = `
      <div class="announcement-popup">
        <div class="popup-header" style="background:${color}">
          <span class="popup-type">${item.typeLabel}</span>
          <span class="popup-title">${this.escapeHtml(item.title)}</span>
          <span class="popup-close" onclick="AnnouncementModule.closeDetail()">×</span>
        </div>
        <div class="popup-body">
          <div class="popup-time">发布时间：${item.publishTime || ''}</div>
          <div class="popup-content">${this.escapeHtml(item.content || '').replace(/\n/g, '<br>')}</div>
        </div>
        <div class="popup-footer">
          <button class="popup-btn-primary" onclick="AnnouncementModule.closeDetail()">关闭</button>
        </div>
      </div>
    `;

    document.body.appendChild(overlay);
    requestAnimationFrame(() => overlay.classList.add('active'));
  },

  closeDetail() {
    const overlay = document.getElementById('announcementDetailOverlay');
    if (overlay) {
      overlay.classList.remove('active');
      setTimeout(() => overlay.remove(), 250);
    }
  },

  // ===================== 公告列表（全部）=====================

  showList() {
    const list = this.getAllAnnouncements();
    const existing = document.getElementById('announcementListOverlay');
    if (existing) existing.remove();

    const typeColorMap = {
      release: '#165DFF',
      system: '#409eff',
      activity: '#52c41a'
    };

    const itemsHtml = list.map(item => {
      const color = typeColorMap[item.type] || '#ff6b35';
      return `
        <div class="list-item" onclick="AnnouncementModule.showDetail('${item.id}')">
          <div class="list-item-header">
            <span class="list-item-tag" style="background:${color}">${item.typeLabel}</span>
            <span class="list-item-title">${this.escapeHtml(item.title)}</span>
          </div>
          <div class="list-item-summary">${this.escapeHtml(item.summary || '')}</div>
          <div class="list-item-time">${item.publishTime || ''}</div>
        </div>
      `;
    }).join('');

    const overlay = document.createElement('div');
    overlay.id = 'announcementListOverlay';
    overlay.className = 'announcement-popup-overlay';
    overlay.onclick = (e) => { if (e.target === overlay) this.closeList(); };

    overlay.innerHTML = `
      <div class="announcement-list-popup">
        <div class="list-header">
          <span class="list-title">通知公告</span>
          <span class="list-close" onclick="AnnouncementModule.closeList()">×</span>
        </div>
        <div class="list-body">${itemsHtml}</div>
      </div>
    `;

    document.body.appendChild(overlay);
    requestAnimationFrame(() => overlay.classList.add('active'));
  },

  closeList() {
    const overlay = document.getElementById('announcementListOverlay');
    if (overlay) {
      overlay.classList.remove('active');
      setTimeout(() => overlay.remove(), 250);
    }
  },

  // ===================== 初始化入口 =====================

  /**
   * APP端首页初始化：渲染轮播 + 显示弹窗
   * @param {string} carouselContainerId 轮播容器ID
   */
  initApp(carouselContainerId = 'announcementCarouselContainer') {
    this.renderCarousel(carouselContainerId);
    this.showPopup();
  },

  /**
   * PC端首页初始化：渲染轮播 + 显示弹窗
   * @param {string} carouselContainerId 轮播容器ID
   */
  initPC(carouselContainerId = 'pcAnnouncementContainer') {
    this.renderCarouselPC(carouselContainerId);
    this.showPopup();
  },

  // ===================== 工具 =====================

  escapeHtml(str) {
    if (!str) return '';
    return String(str)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }
};

// 暴露到全局
if (typeof window !== 'undefined') {
  window.AnnouncementModule = AnnouncementModule;
}
