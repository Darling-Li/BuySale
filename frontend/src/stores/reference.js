import { defineStore } from 'pinia'
import { tradeApi } from '../api/trade'

export const useReferenceStore = defineStore('reference', {
  state: () => ({
    productTypes: [],
    productUnits: [],
    warehouses: [],
    customerCompanies: [],
    products: [],
    loading: false
  }),
  actions: {
    async loadAll() {
      this.loading = true
      try {
        const [productTypes, productUnits, warehouses, customerCompanies, products] = await Promise.all([
          tradeApi.productTypes(),
          tradeApi.referenceUnits(),
          tradeApi.warehouses(),
          tradeApi.customerCompanies(),
          tradeApi.referenceProducts()
        ])
        this.productTypes = productTypes
        this.productUnits = productUnits
        this.warehouses = warehouses
        this.customerCompanies = customerCompanies
        this.products = products
      } finally {
        this.loading = false
      }
    },
    async loadProductTypes() {
      this.productTypes = await tradeApi.productTypes()
    },
    async loadProductUnits() {
      this.productUnits = await tradeApi.referenceUnits()
    },
    async loadWarehouses() {
      this.warehouses = await tradeApi.warehouses()
    },
    async loadCustomerCompanies() {
      this.customerCompanies = await tradeApi.customerCompanies()
    },
    async loadProducts() {
      this.products = await tradeApi.referenceProducts()
    }
  }
})
