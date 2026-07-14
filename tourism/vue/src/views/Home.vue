<template>
  <div class="home">
    <el-carousel :interval="5200" height="620px" class="hero">
      <el-carousel-item
        v-for="(banner, index) in displayBanners"
        :key="banner.id"
      >
        <div
          class="hero-slide"
          :style="{
            backgroundImage:
              'linear-gradient(90deg,rgba(5,35,29,.78),rgba(5,35,29,.08)),url(' +
              banner.imageUrl +
              ')',
          }"
        >
          <div class="hero-copy">
            <p class="eyebrow">
              DISCOVER GUILIN · {{ String(index + 1).padStart(2, "0") }}
            </p>
            <h1>{{ banner.title }}</h1>
            <p>
              不从攻略堆里迷路，让 AI
              根据天数、同行人和偏好，直接生成可视化桂林路线。
            </p>
            <div class="hero-actions">
              <el-button class="primary-cta" @click="$router.push('/route')">
                立即规划我的行程 <i class="el-icon-right" />
              </el-button>
              <el-button class="ghost" @click="$router.push('/scenic')">
                浏览真实景点
              </el-button>
            </div>
          </div>
        </div>
      </el-carousel-item>
    </el-carousel>

    <section class="planner-strip">
      <div>
        <span class="step">01</span><b>告诉 AI 你想怎么玩</b>
        <small>天数 · 预算 · 同行人 · 兴趣</small>
      </div>
      <i class="el-icon-right" />
      <div>
        <span class="step">02</span><b>获得地图路线</b>
        <small>真实景点 · 住宿建议 · 交通提示</small>
      </div>
      <i class="el-icon-right" />
      <div>
        <span class="step">03</span><b>下单并生成日程</b>
        <small>预订门票酒店，导出移动日程</small>
      </div>
      <el-button round @click="$router.push('/route')">开始规划</el-button>
    </section>

    <div class="page-container content">
      <div class="section-head">
        <div>
          <p class="eyebrow dark">CURATED PLACES</p>
          <h2>真实桂林，值得停留</h2>
        </div>
        <el-link @click="$router.push('/scenic')">查看全部景点 →</el-link>
      </div>
      <div class="spot-grid">
        <article
          v-for="(spot, index) in hotSpots"
          :key="spot.id"
          :class="['spot-card', 'spot-' + index]"
          @click="$router.push('/scenic/' + spot.id)"
        >
          <img :src="spot.cover || '/img/xiangbi.jpg'" :alt="spot.name" />
          <div class="shade" />
          <div class="spot-info">
            <span>{{ spot.city || "桂林" }}</span>
            <h3>{{ spot.name }}</h3>
            <p>{{ spot.description }}</p>
          </div>
        </article>
      </div>

      <div class="section-head guide-head">
        <div>
          <p class="eyebrow dark">TRAVEL INSPIRATION</p>
          <h2>把灵感变成路线</h2>
        </div>
      </div>
      <div class="guide-grid">
        <article
          v-for="guide in guides"
          :key="guide.id"
          @click="$router.push('/guide/' + guide.id)"
        >
          <img :src="guide.cover || '/img/longji.jpg'" :alt="guide.title" />
          <div>
            <small>桂林旅行灵感</small>
            <h3>{{ guide.title }}</h3>
            <span><i class="el-icon-view" /> {{ guide.viewCount || 0 }}</span>
          </div>
        </article>
      </div>

      <section class="journey-reviews" aria-labelledby="journey-review-title">
        <div class="section-head review-head">
          <div>
            <p class="eyebrow dark">TRAVELER STORIES</p>
            <h2 id="journey-review-title">他们的桂林旅程</h2>
            <p class="review-subtitle">
              来自已完成规划与日程导出的真实体验，所有内容均经平台审核。
            </p>
          </div>
          <span v-if="approvedReviews.length" class="approved-badge">
            <i class="el-icon-circle-check" /> 已审核评价
          </span>
        </div>

        <div v-if="approvedReviews.length" class="review-grid">
          <article
            v-for="review in approvedReviews"
            :key="review.id"
            class="review-card"
          >
            <div class="review-card-head">
              <div class="review-avatar">{{ reviewerInitial(review) }}</div>
              <div class="review-user">
                <strong>{{ reviewerName(review) }}</strong>
                <time :datetime="review.createTime">
                  {{ formatReviewTime(review.createTime) }}
                </time>
              </div>
              <el-rate
                :value="normalizedRating(review.rating)"
                disabled
                :colors="['#d2b259', '#d2b259', '#d2b259']"
                score-template="{value}"
                aria-label="旅程评分"
              />
            </div>
            <p class="review-content">{{ review.content }}</p>
            <div class="review-foot">
              <span><i class="el-icon-location-outline" /> 桂林旅程体验</span>
              <span><i class="el-icon-circle-check" /> 平台审核通过</span>
            </div>
          </article>
        </div>

        <div v-else class="review-empty">
          <i class="el-icon-chat-dot-round" />
          <div>
            <h3>首批旅程评价正在审核中</h3>
            <p>完成规划、生成并导出日程后，你也可以分享真实的桂林体验。</p>
          </div>
          <el-button plain round @click="$router.push('/route')">
            去规划我的旅程
          </el-button>
        </div>
      </section>
    </div>
  </div>
</template>

<script>
export default {
  data() {
    return {
      banners: [],
      hotSpots: [],
      guides: [],
      reviews: [],
    };
  },
  computed: {
    displayBanners() {
      return this.banners.length
        ? this.banners
        : [
            {
              id: "guilin-fallback",
              title: "把桂林山水，装进你的下一段旅程",
              imageUrl: "/img/lijiang.jpg",
            },
          ];
    },
    approvedReviews() {
      return this.reviews
        .filter(
          (review) =>
            Number(review.status) === 1 &&
            review.targetType === "system" &&
            Number(review.targetId) === 0 &&
            String(review.content || "").trim()
        )
        .slice(0, 6);
    },
  },
  async created() {
    const [bannerResult, scenicResult, guideResult, reviewResult] =
      await Promise.all([
        this.$http.get("/banner/list").catch(() => ({ data: [] })),
        this.$http
          .get("/scenic/list", { params: { page: 1, size: 6 } })
          .catch(() => ({ data: { records: [] } })),
        this.$http
          .get("/guide/list", { params: { page: 1, size: 3 } })
          .catch(() => ({ data: { records: [] } })),
        this.$http
          .get("/comment/list", {
            params: {
              page: 1,
              size: 6,
              targetType: "system",
              targetId: 0,
            },
          })
          .catch(() => ({ data: { records: [] } })),
      ]);

    this.banners = bannerResult.data?.records || bannerResult.data || [];
    this.hotSpots = scenicResult.data?.records || [];
    this.guides = guideResult.data?.records || [];
    this.reviews = reviewResult.data?.records || [];
  },
  methods: {
    normalizedRating(rating) {
      const value = Number(rating);
      return Number.isFinite(value) ? Math.min(5, Math.max(0, value)) : 0;
    },
    reviewerName(review) {
      if (!review.userId) return "桂林旅行者";
      return `桂林旅行者 #${String(review.userId).padStart(3, "0")}`;
    },
    reviewerInitial(review) {
      if (!review.userId) return "旅";
      return String(review.userId).slice(-1);
    },
    formatReviewTime(value) {
      if (!value) return "近期分享";
      const date = new Date(value);
      if (Number.isNaN(date.getTime())) return String(value).slice(0, 10);
      return new Intl.DateTimeFormat("zh-CN", {
        year: "numeric",
        month: "2-digit",
        day: "2-digit",
      }).format(date);
    },
  },
};
</script>

<style lang="less" scoped>
.home {
  background: #f7f5ef;
  color: #173d35;
}

.hero-slide {
  height: 620px;
  background: center/cover no-repeat;
  display: flex;
  align-items: center;
}

.hero-copy {
  width: 1200px;
  max-width: calc(100% - 48px);
  margin: auto;
  color: #fff;
}

.eyebrow {
  font-size: 12px;
  letter-spacing: 3px;
  color: #ddc37e;
  font-weight: 700;
}

.hero-copy h1 {
  font: 600 58px/1.15 "Microsoft YaHei";
  margin: 18px 0;
  max-width: 720px;
}

.hero-copy > p:not(.eyebrow) {
  max-width: 600px;
  font-size: 17px;
  line-height: 1.8;
  color: rgba(255, 255, 255, 0.85);
}

.hero-actions {
  display: flex;
  gap: 12px;
  margin-top: 34px;
}

.primary-cta {
  background: #dfc47f;
  border-color: #dfc47f;
  color: #173d35;
  font-weight: 700;
  height: 48px;
  padding: 0 28px;
}

.ghost {
  height: 48px;
  background: rgba(255, 255, 255, 0.08);
  color: #fff;
  border-color: rgba(255, 255, 255, 0.5);
}

.planner-strip {
  position: relative;
  z-index: 3;
  max-width: 1160px;
  margin: -54px auto 0;
  background: #fff;
  box-shadow: 0 16px 45px rgba(24, 64, 54, 0.12);
  display: flex;
  align-items: center;
  gap: 22px;
  padding: 28px 36px;
  border-radius: 4px;
}

.planner-strip > div {
  display: grid;
  grid-template-columns: auto 1fr;
  column-gap: 12px;
  flex: 1;
}

.planner-strip .step {
  grid-row: 1/3;
  font: 26px serif;
  color: #c8a956;
}

.planner-strip b {
  font-size: 15px;
}

.planner-strip small {
  color: #8b9793;
  margin-top: 5px;
}

.planner-strip > .el-button {
  background: #174f43;
  color: #fff;
  border: 0;
}

.content {
  padding: 100px 0;
}

.section-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  margin-bottom: 28px;
}

.dark {
  color: #9c7c31;
  margin: 0 0 8px;
}

.section-head h2 {
  font-size: 34px;
  margin: 0;
}

.spot-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  grid-auto-rows: 285px;
  gap: 18px;
}

.spot-card {
  position: relative;
  overflow: hidden;
  cursor: pointer;
  border-radius: 3px;
}

.spot-card:first-child {
  grid-column: span 2;
}

.spot-card img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: 0.6s;
}

.spot-card:hover img {
  transform: scale(1.06);
}

.shade {
  position: absolute;
  inset: 0;
  background: linear-gradient(0deg, rgba(3, 30, 24, 0.82), transparent 70%);
}

.spot-info {
  position: absolute;
  left: 24px;
  right: 24px;
  bottom: 20px;
  color: #fff;
}

.spot-info span,
.guide-grid small {
  font-size: 11px;
  letter-spacing: 2px;
  color: #e0c77f;
}

.spot-info h3 {
  font-size: 24px;
  margin: 6px 0;
}

.spot-info p {
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  color: rgba(255, 255, 255, 0.72);
  font-size: 13px;
}

.guide-head {
  margin-top: 90px;
}

.guide-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 22px;
}

.guide-grid article {
  background: #fff;
  cursor: pointer;
}

.guide-grid img {
  width: 100%;
  height: 210px;
  object-fit: cover;
}

.guide-grid article > div {
  padding: 22px;
}

.guide-grid h3 {
  font-size: 18px;
  margin: 10px 0;
  color: #173d35;
}

.guide-grid span {
  color: #9aa4a0;
  font-size: 12px;
}

.journey-reviews {
  margin-top: 90px;
  padding: 42px;
  border-radius: 4px;
  background: #f0eee6;
}

.review-head {
  align-items: center;
}

.review-subtitle {
  margin: 12px 0 0;
  color: #75827e;
  line-height: 1.7;
}

.approved-badge {
  flex: none;
  padding: 9px 14px;
  border: 1px solid rgba(23, 79, 67, 0.15);
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.65);
  color: #477064;
  font-size: 12px;
}

.review-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 18px;
}

.review-card {
  display: flex;
  min-height: 210px;
  flex-direction: column;
  padding: 24px;
  border: 1px solid rgba(23, 61, 53, 0.07);
  border-radius: 4px;
  background: #fff;
  box-shadow: 0 12px 30px rgba(23, 61, 53, 0.06);
}

.review-card-head {
  display: flex;
  align-items: center;
  gap: 12px;
}

.review-avatar {
  display: grid;
  width: 42px;
  height: 42px;
  flex: none;
  place-items: center;
  border-radius: 50%;
  background: #174f43;
  color: #f2dda5;
  font: 700 15px/1 serif;
}

.review-user {
  min-width: 0;
  flex: 1;
}

.review-user strong,
.review-user time {
  display: block;
}

.review-user strong {
  overflow: hidden;
  color: #173d35;
  font-size: 14px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.review-user time {
  margin-top: 5px;
  color: #a1aaa6;
  font-size: 11px;
}

.review-card ::v-deep .el-rate {
  flex: none;
  white-space: nowrap;
}

.review-card ::v-deep .el-rate__icon {
  margin-right: 1px;
  font-size: 15px;
}

.review-content {
  display: -webkit-box;
  overflow: hidden;
  min-height: 72px;
  margin: 22px 0;
  color: #4d5f59;
  font-size: 14px;
  line-height: 1.8;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 3;
}

.review-foot {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  margin-top: auto;
  padding-top: 15px;
  border-top: 1px solid #f0f1ed;
  color: #91a09b;
  font-size: 11px;
}

.review-foot span:last-child {
  color: #547b70;
}

.review-empty {
  display: flex;
  align-items: center;
  gap: 20px;
  min-height: 120px;
  padding: 28px 32px;
  border: 1px dashed rgba(23, 79, 67, 0.2);
  background: rgba(255, 255, 255, 0.55);
}

.review-empty > i {
  color: #b99a4e;
  font-size: 38px;
}

.review-empty > div {
  flex: 1;
}

.review-empty h3 {
  margin: 0 0 8px;
  font-size: 17px;
}

.review-empty p {
  margin: 0;
  color: #82908b;
  font-size: 13px;
}

.review-empty .el-button {
  color: #174f43;
  border-color: #174f43;
}

@media (max-width: 900px) {
  .hero-copy h1 {
    font-size: 40px;
  }

  .planner-strip {
    margin: 0;
    flex-direction: column;
    align-items: stretch;
    border-radius: 0;
  }

  .planner-strip > i {
    display: none;
  }

  .spot-grid,
  .guide-grid,
  .review-grid {
    grid-template-columns: 1fr;
  }

  .spot-card:first-child {
    grid-column: auto;
  }

  .content {
    padding: 60px 20px;
  }

  .journey-reviews {
    margin-top: 60px;
    padding: 28px 20px;
  }

  .review-head,
  .review-empty {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
