import { Canvas } from '@tarojs/components'
import Taro from '@tarojs/taro'
import { useEffect } from 'react'

interface Props {
  /** 数值序列（时间正序） */
  values: number[]
  /** 画布高度 px */
  height?: number
  /** 折线颜色 */
  lineColor?: string
  /** 空数据提示 */
  emptyText?: string
}

/**
 * 轻量折线图（Canvas 2d，无第三方图表库依赖）
 */
export default function LineChart({
  values,
  height = 150,
  lineColor = '#FFFFFF',
  emptyText = '暂无数据'
}: Props) {
  useEffect(() => {
    const timer = setTimeout(draw, 100)
    return () => clearTimeout(timer)
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [values, height, lineColor])

  const draw = () => {
    const query = Taro.createSelectorQuery()
    query
      .select('#cash-line-chart')
      .fields({ node: true, size: true })
      .exec(res => {
        if (!res || !res[0] || !res[0].node) return
        const canvas = res[0].node
        const width: number = res[0].width
        const ctx = canvas.getContext('2d')
        const dpr = Taro.getSystemInfoSync().pixelRatio || 2
        canvas.width = width * dpr
        canvas.height = height * dpr
        ctx.scale(dpr, dpr)
        ctx.clearRect(0, 0, width, height)

        if (!values || values.length === 0) {
          ctx.fillStyle = 'rgba(255,255,255,0.6)'
          ctx.font = '13px sans-serif'
          ctx.textAlign = 'center'
          ctx.fillText(emptyText, width / 2, height / 2)
          return
        }

        const data = values.length === 1 ? [values[0], values[0]] : values
        const padX = 6
        const padTop = 14
        const padBottom = 16
        let min = Math.min(...data)
        let max = Math.max(...data)
        if (min === max) {
          min -= 1
          max += 1
        }
        const range = max - min
        const w = width - padX * 2
        const h = height - padTop - padBottom
        const x = (i: number) => padX + (w * i) / (data.length - 1)
        const y = (v: number) => padTop + h - ((v - min) / range) * h

        // 渐变填充
        const grad = ctx.createLinearGradient(0, padTop, 0, padTop + h + padBottom)
        grad.addColorStop(0, hexToRgba(lineColor, 0.35))
        grad.addColorStop(1, hexToRgba(lineColor, 0.02))
        ctx.beginPath()
        ctx.moveTo(x(0), y(data[0]))
        for (let i = 1; i < data.length; i++) ctx.lineTo(x(i), y(data[i]))
        ctx.lineTo(x(data.length - 1), padTop + h + padBottom)
        ctx.lineTo(x(0), padTop + h + padBottom)
        ctx.closePath()
        ctx.fillStyle = grad
        ctx.fill()

        // 折线
        ctx.beginPath()
        ctx.moveTo(x(0), y(data[0]))
        for (let i = 1; i < data.length; i++) ctx.lineTo(x(i), y(data[i]))
        ctx.strokeStyle = lineColor
        ctx.lineWidth = 2
        ctx.lineJoin = 'round'
        ctx.lineCap = 'round'
        ctx.stroke()

        // 末点圆点
        const lx = x(data.length - 1)
        const ly = y(data[data.length - 1])
        ctx.beginPath()
        ctx.arc(lx, ly, 3.5, 0, Math.PI * 2)
        ctx.fillStyle = lineColor
        ctx.fill()
        ctx.beginPath()
        ctx.arc(lx, ly, 1.6, 0, Math.PI * 2)
        ctx.fillStyle = '#FFFFFF'
        ctx.fill()
      })
  }

  return (
    <Canvas
      id='cash-line-chart'
      type='2d'
      style={{ width: '100%', height: `${height}px` }}
    />
  )
}

function hexToRgba(hex: string, alpha: number): string {
  const m = hex.replace('#', '')
  const r = parseInt(m.substring(0, 2), 16)
  const g = parseInt(m.substring(2, 4), 16)
  const b = parseInt(m.substring(4, 6), 16)
  return `rgba(${r},${g},${b},${alpha})`
}
