import { defineStore } from 'pinia'
import { get } from '@/api/request'

/** 公开合规配置、小程序首审灰度模块开关与可配置退款规则缓存 */
export const useComplianceStore = defineStore('compliance', {
  state: () => ({
    loaded: false,
    defaultCity: '重庆市',
    rankStandard: 'GB-GP-18',
    auditMode: false,
    modules: { forum: true, im: true, shop: true, promo: true, coach: true },
    notice: '绿色智力竞技 · 严禁赌博 · 掼豆仅作不可提现内部积分',
    boundary: '本平台前台等级主标准采用 GB-GP 18级双轨体系（兼设沙坪坝区掼牌运动协会 SPX 001~006 团体标准映射），属行业协会体系内资质，非国家标准或职业资格。',
    rewardBeans: 100,
    autoApprove: true,
    enforceConsume: false,
    blockUnderAge: 16,
    refundRules: [],
    refundRuleMap: {},
    privacyItems: []
  }),
  actions: {
    async load(force = false) {
      if (this.loaded && !force) return
      try {
        const r = await get('/app/compliance/public', null, { silent: true })
        if (r.data) {
          Object.assign(this, r.data)
          this.loaded = true
        }
      } catch {
        /* 保持安全默认值 */
      }
    },
    ruleFor(bizType, fallbackTitle = '') {
      if (bizType && this.refundRuleMap?.[bizType]) return this.refundRuleMap[bizType]
      const t = String(fallbackTitle || '')
      if (t.includes('赛')) return this.refundRuleMap?.EVENT
      if (t.includes('卡')) return this.refundRuleMap?.CARD
      if (t.includes('桌') || t.includes('台费')) return this.refundRuleMap?.TABLE
      if (t.includes('课') || t.includes('考')) return this.refundRuleMap?.COURSE
      if (t.includes('商城') || t.includes('商品') || t.includes('购')) return this.refundRuleMap?.SHOP
      if (t.includes('约局') || t.includes('搭子')) return this.refundRuleMap?.MATCH
      return this.refundRules?.[0] || null
    }
  }
})
