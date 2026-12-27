import { useConfirm } from 'primevue/useconfirm'
import type { ConfirmationOptions } from 'primevue/confirmationoptions'
import { useToast } from 'primevue/usetoast'

export type AppConfirmationOptions = Pick<
  ConfirmationOptions,
  'accept' | 'acceptLabel' | 'header' | 'message' | 'reject' | 'rejectLabel'
> & {
  message: string
}

export function useAppConfirm() {
  const confirmation = useConfirm()

  return {
    require(options: AppConfirmationOptions) {
      confirmation.require({
        acceptLabel: 'Confirm',
        rejectLabel: 'Cancel',
        ...options,
      })
    },
  }
}

export function useAppToast() {
  const toast = useToast()

  return {
    success(detail: string, summary = 'Success') {
      toast.add({ severity: 'success', summary, detail, life: 3500 })
    },
    info(detail: string, summary = 'Information') {
      toast.add({ severity: 'info', summary, detail, life: 3500 })
    },
    warn(detail: string, summary = 'Warning') {
      toast.add({ severity: 'warn', summary, detail, life: 4500 })
    },
    error(detail: string, summary = 'Something went wrong') {
      toast.add({ severity: 'error', summary, detail, life: 5000 })
    },
  }
}
