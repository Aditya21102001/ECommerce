export type ProductStatus = 'DRAFT' | 'ACTIVE' | 'INACTIVE' | 'REJECTED'

export interface ProductCategory {
  id: number
  name: string
  slug: string
}

export interface ProductImage {
  id: number
  imageUrl: string
  altText: string | null
  displayOrder: number
  primaryImage: boolean
}

export interface ProductResponse {
  id: number
  sellerId: number
  sellerName: string
  name: string
  sku: string
  description: string | null
  price: number
  currency: string
  status: ProductStatus
  availableQuantity: number
  categories: ProductCategory[]
  images: ProductImage[]
  createdAt: string
  updatedAt: string
}

export interface CategoryResponse {
  id: number
  name: string
  slug: string
  description: string | null
  active: boolean
  parentCategoryId: number | null
  parentCategoryName: string | null
  createdAt: string
  updatedAt: string
}

export type ProductSort =
  | 'createdAt,desc'
  | 'price,asc'
  | 'price,desc'
  | 'name,asc'

export interface ProductFilters {
  name: string
  categoryId: number | null
  minPrice: number | null
  maxPrice: number | null
  sort: ProductSort
}
