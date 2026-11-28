export interface HomePageData {
  hero: {
    badge: string
    title: string
    highlight: string
    description: string
  }
  stats: {
    members: number
    averageRating: number
    satisfaction: number
  }
  services: Array<{
    id: number
    icon: string
    title: string
    description: string
  }>
  coaches: Array<{
    id: number
    name: string
    photoUrl: string
    rating: number
    role: string
    specialty: string
    description: string
    diplomas: string[]
  }>
  testimonials: Array<{
    id: number
    photoUrl: string
    goal: string
    duration: string
    result: string
    quote: string
    name: string
    age: number
  }>
  plans: Array<{
    id: number
    highlighted: boolean
    name: string
    description: string
    priceMonthly: number
    features: string[]
  }>
}

export interface MessageResponse {
  message: string
}
