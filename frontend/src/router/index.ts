import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import PublicLayout from '../layouts/PublicLayout.vue'
import WorkspaceLayout from '../layouts/WorkspaceLayout.vue'
import { useAuthStore } from '../stores/authStore'
import { pinia } from '../stores'
import type { NavigationItem } from '../types/common'
import { homeRouteForUser } from '../utils/auth'

const adminNavigation: NavigationItem[] = [
  { label: 'Overview', to: '/admin' },
  { label: 'Users', to: '/admin/users' },
  { label: 'Sellers', to: '/admin/sellers' },
  { label: 'Categories', to: '/admin/categories' },
  { label: 'Products', to: '/admin/products' },
  { label: 'Orders', to: '/admin/orders' },
  { label: 'Stores', to: '/admin/stores' },
  { label: 'Commissions', to: '/admin/commissions' },
  { label: 'Seller earnings', to: '/admin/seller-earnings' },
]

const sellerNavigation: NavigationItem[] = [
  { label: 'Overview', to: '/seller' },
  { label: 'Products', to: '/seller/products' },
  { label: 'Orders', to: '/seller/orders' },
  { label: 'Store profile', to: '/seller/store' },
  { label: 'Earnings', to: '/seller/earnings' },
]

const customerNavigation: NavigationItem[] = [
  { label: 'Browse products', to: '/customer' },
  { label: 'Shopping cart', to: '/customer/cart' },
  { label: 'My orders', to: '/customer/orders' },
  { label: 'Delivery profile', to: '/customer/profile' },
]

const routes: RouteRecordRaw[] = [
  {
    path: '/',
    component: PublicLayout,
    children: [
      {
        path: '',
        name: 'home',
        component: () => import('../pages/public/HomePage.vue'),
      },
      {
        path: 'login',
        name: 'login',
        component: () => import('../pages/auth/Login.vue'),
        meta: { guestOnly: true },
      },
      {
        path: 'register/customer',
        name: 'customer-register',
        component: () => import('../pages/auth/CustomerRegister.vue'),
        meta: { guestOnly: true },
      },
      {
        path: 'register/seller',
        name: 'seller-register',
        component: () => import('../pages/auth/SellerRegister.vue'),
        meta: { guestOnly: true },
      },
      {
        path: 'seller-pending',
        name: 'seller-pending',
        component: () => import('../pages/auth/SellerPendingPage.vue'),
        meta: { requiresAuth: true, roles: ['SELLER'] },
      },
      {
        path: 'forbidden',
        name: 'forbidden',
        component: () => import('../pages/auth/ForbiddenPage.vue'),
      },
    ],
  },
  {
    path: '/admin',
    component: WorkspaceLayout,
    props: { workspace: 'Admin', sidebarItems: adminNavigation },
    meta: { requiresAuth: true, roles: ['ADMIN'] },
    children: [
      { path: 'seller-earnings', name: 'admin-seller-earnings', component: () => import('../pages/seller/SellerEarningsPage.vue') },
      { path: 'commissions', name: 'admin-commissions', component: () => import('../pages/admin/AdminCommissionsPage.vue') },
      { path: 'stores', name: 'admin-stores', component: () => import('../pages/admin/AdminStoresPage.vue') },
      {
        path: '',
        name: 'admin-home',
        component: () => import('../pages/admin/AdminHomePage.vue'),
      },
      {
        path: 'users',
        name: 'admin-users',
        component: () => import('../pages/admin/AdminUsersPage.vue'),
      },
      {
        path: 'sellers',
        name: 'admin-sellers',
        component: () => import('../pages/admin/AdminSellersPage.vue'),
      },
      {
        path: 'categories',
        name: 'admin-categories',
        component: () => import('../pages/admin/AdminCategoriesPage.vue'),
      },
      {
        path: 'products',
        name: 'admin-products',
        component: () => import('../pages/admin/AdminProductsPage.vue'),
      },
      {
        path: 'orders',
        name: 'admin-orders',
        component: () => import('../pages/admin/AdminOrdersPage.vue'),
      },
    ],
  },
  {
    path: '/seller',
    component: WorkspaceLayout,
    props: { workspace: 'Seller', sidebarItems: sellerNavigation },
    meta: { requiresAuth: true, roles: ['SELLER'] },
    children: [
      { path: 'earnings', name: 'seller-earnings', component: () => import('../pages/seller/SellerEarningsPage.vue') },
      {
        path: '',
        name: 'seller-home',
        component: () => import('../pages/seller/SellerHomePage.vue'),
      },
      {
        path: 'products',
        name: 'seller-products',
        component: () => import('../pages/seller/SellerProductsPage.vue'),
      },
      {
        path: 'orders',
        name: 'seller-orders',
        component: () => import('../pages/seller/SellerOrdersPage.vue'),
      },
      {
        path: 'store',
        name: 'seller-store',
        component: () => import('../pages/seller/SellerStorePage.vue'),
      },
    ],
  },
  {
    path: '/customer',
    component: WorkspaceLayout,
    props: { workspace: 'Customer', sidebarItems: customerNavigation },
    meta: { requiresAuth: true, roles: ['CUSTOMER'] },
    children: [
      { path: 'profile', name: 'customer-profile', component: () => import('../components/customer/CustomerProfile.vue') },
      {
        path: '',
        name: 'customer-home',
        component: () => import('../pages/customer/CustomerHomePage.vue'),
      },
      {
        path: 'cart',
        name: 'customer-cart',
        component: () => import('../pages/customer/CartPage.vue'),
      },
      {
        path: 'checkout',
        name: 'customer-checkout',
        component: () => import('../pages/customer/CheckoutPage.vue'),
      },
      {
        path: 'orders',
        name: 'customer-orders',
        component: () => import('../pages/customer/CustomerOrdersPage.vue'),
      },
      {
        path: 'orders/:orderId',
        name: 'customer-order-details',
        component: () => import('../pages/customer/CustomerOrderDetailsPage.vue'),
      },
      {
        path: 'products/:productId',
        name: 'customer-product-details',
        component: () => import('../pages/customer/ProductDetailsPage.vue'),
      },
    ],
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'not-found',
    component: () => import('../pages/public/NotFoundPage.vue'),
  },
]

export const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
})

router.beforeEach(async (to) => {
  const authStore = useAuthStore(pinia)

  try {
    await authStore.initialize()
  } catch {
    if (to.meta.requiresAuth || to.meta.guestOnly) {
      const query = to.meta.requiresAuth
        ? { reason: 'session-check-failed', redirect: to.fullPath }
        : { reason: 'session-check-failed' }
      return { name: 'login', query }
    }
  }

  authStore.expireIfNeeded()

  if ((to.name === 'home' || to.meta.guestOnly) && authStore.isAuthenticated && authStore.user) {
    return homeRouteForUser(authStore.user)
  }

  if (to.meta.requiresAuth && !authStore.isAuthenticated) {
    const query = authStore.sessionExpired
      ? { reason: 'session-expired', redirect: to.fullPath }
      : { redirect: to.fullPath }
    return { name: 'login', query }
  }

  const user = authStore.user
  if (to.meta.roles && (!user || !to.meta.roles.includes(user.role))) {
    return { name: 'forbidden' }
  }

  if (to.name === 'seller-pending' && user?.sellerStatus === 'APPROVED') {
    return { name: 'seller-home' }
  }

  if (
    to.meta.roles?.includes('SELLER') &&
    user?.role === 'SELLER' &&
    user.sellerStatus !== 'APPROVED' &&
    to.name !== 'seller-pending'
  ) {
    return { name: 'seller-pending' }
  }

  return true
})
