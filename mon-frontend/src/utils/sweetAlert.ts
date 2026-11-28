import type { SweetAlertIcon } from 'sweetalert2'

async function getDialog() {
  const [{ default: SweetAlert }] = await Promise.all([
    import('sweetalert2'),
    import('sweetalert2/dist/sweetalert2.min.css'),
  ])
  return SweetAlert.mixin({
    buttonsStyling: false,
    reverseButtons: true,
    customClass: {
      popup: 'fitgoal-swal',
      title: 'fitgoal-swal-title',
      htmlContainer: 'fitgoal-swal-text',
      confirmButton: 'fitgoal-swal-confirm',
      cancelButton: 'fitgoal-swal-cancel',
      input: 'fitgoal-swal-input',
    },
  })
}

export async function confirmAlert({
  title,
  text,
  confirmText = 'Confirmer',
  cancelText = 'Annuler',
  icon = 'warning',
}: {
  title: string
  text?: string
  confirmText?: string
  cancelText?: string
  icon?: SweetAlertIcon
}) {
  const dialog = await getDialog()
  const result = await dialog.fire({
    title,
    text,
    icon,
    showCancelButton: true,
    confirmButtonText: confirmText,
    cancelButtonText: cancelText,
    focusCancel: true,
  })
  return result.isConfirmed
}

export async function promptAlert({
  title,
  text,
  inputLabel,
  inputValue = '',
  confirmText = 'Valider',
  input = 'text',
  inputValidator,
}: {
  title: string
  text?: string
  inputLabel?: string
  inputValue?: string
  confirmText?: string
  input?: 'text' | 'textarea' | 'number'
  inputValidator?: (value: string) => string | null
}) {
  const dialog = await getDialog()
  const result = await dialog.fire({
    title,
    text,
    input,
    inputLabel,
    inputValue,
    inputAttributes: { 'aria-label': inputLabel ?? title },
    showCancelButton: true,
    confirmButtonText: confirmText,
    cancelButtonText: 'Annuler',
    inputValidator,
    preConfirm: (value) => String(value ?? '').trim(),
  })
  return result.isConfirmed ? String(result.value ?? '').trim() : null
}
