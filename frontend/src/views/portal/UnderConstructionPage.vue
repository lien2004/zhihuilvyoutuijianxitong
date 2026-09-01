<template>
  <UnderConstruction v-bind="route.meta.props || {}" />
</template>

<script setup>
import { useRoute } from 'vue-router'
import UnderConstruction from '@/components/UnderConstruction.vue'

const route = useRoute()
</script>
