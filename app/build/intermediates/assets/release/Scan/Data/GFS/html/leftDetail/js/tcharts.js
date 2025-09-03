"use strict";

function _toConsumableArray(arr) { return _arrayWithoutHoles(arr) || _iterableToArray(arr) || _unsupportedIterableToArray(arr) || _nonIterableSpread(); }

function _nonIterableSpread() { throw new TypeError("Invalid attempt to spread non-iterable instance.\nIn order to be iterable, non-array objects must have a [Symbol.iterator]() method."); }

function _unsupportedIterableToArray(o, minLen) { if (!o) return; if (typeof o === "string") return _arrayLikeToArray(o, minLen); var n = Object.prototype.toString.call(o).slice(8, -1); if (n === "Object" && o.constructor) n = o.constructor.name; if (n === "Map" || n === "Set") return Array.from(o); if (n === "Arguments" || /^(?:Ui|I)nt(?:8|16|32)(?:Clamped)?Array$/.test(n)) return _arrayLikeToArray(o, minLen); }

function _iterableToArray(iter) { if (typeof Symbol !== "undefined" && iter[Symbol.iterator] != null || iter["@@iterator"] != null) return Array.from(iter); }

function _arrayWithoutHoles(arr) { if (Array.isArray(arr)) return _arrayLikeToArray(arr); }

function _arrayLikeToArray(arr, len) { if (len == null || len > arr.length) len = arr.length; for (var i = 0, arr2 = new Array(len); i < len; i++) { arr2[i] = arr[i]; } return arr2; }

function _typeof(obj) { "@babel/helpers - typeof"; return _typeof = "function" == typeof Symbol && "symbol" == typeof Symbol.iterator ? function (obj) { return typeof obj; } : function (obj) { return obj && "function" == typeof Symbol && obj.constructor === Symbol && obj !== Symbol.prototype ? "symbol" : typeof obj; }, _typeof(obj); }

/**
 * tcharts JavaScript Library v1.0.0
 *
 * Date: 2021-02-08T21:04Z
 */
;

(function (global, factory) {
  'use strict';

  if ((typeof module === "undefined" ? "undefined" : _typeof(module)) === 'object' && _typeof(module.exports) === 'object') {
    // For CommonJS and CommonJS-like environments where a proper `window`
    // is present, execute the factory and get tcharts.
    // For environments that do not have a `window` with a `document`
    // (such as Node.js), expose a factory as module.exports.
    // This accentuates the need for the creation of a real `window`.
    // e.g. var tcharts = require("tcharts")(window);
    module.exports = global.document ? factory(global, true) : function (w) {
      if (!w.document) {
        throw new Error('tcharts require a window with a document');
      }

      return factory(w);
    };
  } else {
    factory(global);
  }
})(typeof window !== 'undefined' ? window : void 0, function (win, noGlobal) {
  'use strict';

  var tcharts = {
    lineWidth: 3,
    axisY: {},
    axisX: {},
    color: {
      xyAxisLine: '#000000',
      // x、y坐标轴的颜色
      xScale: '#000000',
      // x轴刻度文字的颜色
      yScale: '#007AFF',
      // y轴刻度文字的颜色
      referenceLine: '#bbbbbb',
      // 参考线的颜色
      dataLine: '#007AFF' // 数据线条的颜色

    },
    font: {
      xScale: '24px Microsoft YaHei',
      // x轴刻度文字
      yScale: '24px Microsoft YaHei' // y轴刻度文字

    },
    init: function init(Dom) {
      var _this = this;

      this.lineWidth = window.devicePixelRatio;
      this.font = {
        xScale: 8 * this.lineWidth + 'px Microsoft YaHei',
        // x轴刻度文字
        yScale: 8 * this.lineWidth + 'px Microsoft YaHei' // y轴刻度文字

      }; // 初始化；返回canvas对象

      var canvas = Dom.getElementsByTagName('canvas')[0];

      if (!canvas) {
        canvas = document.createElement('canvas');
        Dom.appendChild(canvas);
      }

      this.setWidthAndHeight(Dom);

      if (!canvas.resizeFlag) {
        // 绑定resize事件
        canvas.resizeFlag = true;
        window.addEventListener('resize', function () {
          _this.setWidthAndHeight(Dom);

          _this.setOption(Dom);
        });
      }

      return canvas;
    },
    setWidthAndHeight: function setWidthAndHeight(Dom, yList) {
      // 设置canvas的宽高
      var canvas = Dom.getElementsByTagName('canvas')[0];
      var lineWidth = this.lineWidth;
      var leng = 3; // 根据Y轴的最大尺度画Y轴距离

      if (yList) {
        var MaxY = this.getMaxY(yList);

        if (MaxY <= 0) {
          MaxY = this.getMinY(yList);
        }

        leng = MaxY.length < 3 ? 3 : MaxY.length;
      }

      canvas.width = Dom.clientWidth * lineWidth;
      canvas.height = Dom.clientHeight * lineWidth;
      canvas.style.width = Dom.clientWidth + 'px';
      canvas.style.height = Dom.clientHeight + 'px';
      return {
        x: 8 * lineWidth + 12 * leng,
        // 坐标轴在canvas上的left坐标
        y: 8 * lineWidth,
        // 坐标轴在canvas上的top坐标
        maxX: canvas.width,
        // 坐标轴在canvas上的right坐标
        maxY: canvas.height - 12 * lineWidth // 坐标轴在canvas上的bottom坐标

      };
    },
    drawAxis: function drawAxis(ctx, axis) {
      // 绘制x、y坐标轴
      // 画Y轴
      ctx.beginPath();
      ctx.lineWidth = this.lineWidth;
      ctx.strokeStyle = this.color.xyAxisLine;
      ctx.moveTo(axis.x, axis.maxY);
      ctx.lineTo(axis.x, axis.y);
      ctx.stroke(); // ctx.lineTo(axis.x - 5, axis.y + 5);
      // ctx.moveTo(axis.x, axis.y);
      // ctx.lineTo(axis.x + 5, axis.y + 5);
      // 画X轴

      ctx.beginPath();
      ctx.lineWidth = this.lineWidth;
      ctx.strokeStyle = this.color.xyAxisLine;
      ctx.moveTo(axis.x, axis.maxY);
      ctx.lineTo(axis.maxX, axis.maxY);
      ctx.stroke(); // 画X轴的参考线

      ctx.beginPath();
      ctx.lineWidth = this.lineWidth / 3;
      ctx.strokeStyle = this.color.referenceLine;

      for (var i = 1; i < 10; i++) {
        ctx.moveTo((axis.maxX - axis.x) / 10 * i + axis.x, axis.maxY);
        ctx.lineTo((axis.maxX - axis.x) / 10 * i + axis.x, axis.y);
      }

      ctx.stroke();
    },
    getMinY: function getMinY(valueList) {
      // 用于获取最小值
      if (!valueList.length) {
        return '0';
      }

      var parseValueList = valueList.map(function (n) {
        return Math.floor(n);
      });
      var minNum = 0;

      for (var i = 0; i < parseValueList.length; i++) {
        if (parseValueList[i] < minNum) {
          minNum = parseValueList[i];
        }
      }

      return String(minNum);
    },
    getMaxY: function getMaxY(valueList) {
      // 用于获取最大值
      if (!valueList.length) {
        return '0';
      }

      var parseValueList = valueList.map(function (n) {
        return Math.ceil(n);
      });
      var maxNum = 0;

      for (var i = 0; i < parseValueList.length; i++) {
        if (parseValueList[i] > maxNum) {
          maxNum = parseValueList[i];
        }
      }

      return String(maxNum);
    },
    getDrawYLineLaw: function getDrawYLineLaw(MaxRectY, MinRectY) {
      // 划线和确定单元格的逻辑，将单元格放在rectYArray这个数组中
      var rectYArray = [];

      if (MinRectY >= 0 && MaxRectY > 0) {
        // 全部为正值的情况
        if (MaxRectY <= 1) {
          rectYArray.push(0.2, 0.4, 0.6, 0.8, 1);
        } else if (MaxRectY <= 2) {
          rectYArray.push(0.4, 0.8, 1.2, 1.6, 2);
        } else if (MaxRectY <= 3) {
          rectYArray.push(0.6, 1.2, 1.8, 2.4, 3);
        } else if (MaxRectY <= 5) {
          rectYArray.push(1, 2, 3, 4, 5);
        } else if (MaxRectY <= 10) {
          rectYArray.push(2, 4, 6, 8, 10);
        } else {
          var str = String(MaxRectY);
          var zeroNumber = MaxRectY.length - 2; // 用于填充的0的数量，规则是判断时只判断前一位或两位

          var fillZero = String(Math.pow(10, zeroNumber)).replace('1', ''); // 然后先判断首位，如果是1，则最大是之前获取到的最大数值，以2/格为单位
          // 如果是2~5，则以5/格为单位
          // 如果是6~9，则以10/格为单位

          if (Number(str[0]) === 1) {
            for (var i = 0; i <= Number(str[0] + str[1]); i = i + 2) {
              rectYArray.push(i + 2 + fillZero);
            }
          } else if (Number(str[0]) >= 2 && Number(str[0]) <= 5) {
            for (var i = 0; i <= Number(str[0] + str[1]); i = i + 5) {
              rectYArray.push(i + 5 + fillZero);
            }
          } else if (Number(str[0]) >= 6 && Number(str[0]) < 10) {
            for (var i = 0; i <= Number(str[0] + str[1]); i = i + 10) {
              rectYArray.push(i + 10 + fillZero);
            }
          }
        }
      } else {
        // 有负值的情况
        if (MaxRectY > 0) {
          // 正负同时存在
          var strTotal = String(MinRectY - MaxRectY).slice(1);

          if (strTotal.length < 2) {
            if (MinRectY >= -1 && MaxRectY <= 1) {
              rectYArray.push(-1, -0.5, 0, 0.5, 1);
            } else if (MinRectY >= -2 && MaxRectY <= 2) {
              rectYArray.push(-2, -1, 0, 1, 2);
            } else if (MinRectY >= -3 && MaxRectY <= 3) {
              rectYArray.push(-3, -2, -1, 0, 1, 2, 3);
            } else if (MinRectY >= -5 && MaxRectY <= 5) {
              rectYArray.push(-5, -4, -3, -2, -1, 0, 1, 2, 3, 4, 5);
            } else {
              rectYArray.push(-10, -8, -6, -4, -2, 0, 2, 4, 6, 8, 10);
            }
          } else {
            if (strTotal.length === 2) {
              var str = 1 + Number(strTotal[0]);

              for (var i = 1; i < strTotal.length; i++) {
                str = str + '0';
              }

              var cell = Math.ceil(str / 10);

              for (var i = 0; i < 10; i++) {
                rectYArray.push(cell * i + Number(MinRectY));
              }
            } else {
              var str = 1 + Number(strTotal[0]);

              for (var i = 1; i < strTotal.length; i++) {
                str = str + '0';
              }

              var cell = Math.ceil(str / 10);

              for (var i = 0; i < 11; i++) {
                var fillZero = String(cell).slice(1);
                rectYArray.push(cell * i + Number(String(MinRectY).slice(1, MinRectY.length - fillZero.length) * 1 + 1 + fillZero) * -1);
              }
            }
          }
        } else {
          // 全部负值
          var str = String(MinRectY - MaxRectY).slice(1);

          if (str.length < 2) {
            if (str <= 1) {
              rectYArray.push(-1, -0.8, -0.6, -0.4, -0.2, 0);
            } else if (str <= 2) {
              rectYArray.push(-2, -1.6, -1.2, -0.8, -0.4, 0);
            } else if (str <= 3) {
              rectYArray.push(-3, -2.4, -1.8, -1.2, -0.6, 0);
            } else if (str <= 5) {
              rectYArray.push(-5, -4, -3, -2, -1, 0);
            } else {
              rectYArray.push(-10, -8, -6, -4, -2, 0);
            }
          } else {
            var zeroNumber = str.length - 2;
            var fillZero = String(Math.pow(10, zeroNumber)).replace('1', '');
            rectYArray.push(0);

            if (Number(str[0]) === 1) {
              for (var i = 0; i <= Number(str[0] + str[1]); i = i + 2) {
                rectYArray.unshift('-' + (i + 2) + fillZero);
              }
            } else if (Number(str[0]) >= 2 && Number(str[0]) <= 5) {
              for (var i = 0; i <= Number(str[0] + str[1]); i = i + 5) {
                rectYArray.unshift('-' + (i + 5) + fillZero);
              }
            } else if (Number(str[0]) >= 6 && Number(str[0]) < 10) {
              for (var i = 0; i <= Number(str[0] + str[1]); i = i + 10) {
                rectYArray.unshift('-' + (i + 10) + fillZero);
              }
            }
          }

          console.log('getDrawYLineLaw', str, zeroNumber, fillZero, rectYArray);
        }
      }

      return rectYArray;
    },
    drawYLine: function drawYLine(ctx, axis, YLineLaw) {
      // 画y轴参考线和坐标数字
      // 在得到单元格后，开始绘图，绘出y轴上每个单元格的直线
      var yMaxPoint = axis.y + 20; // 最上面的y轴坐标

      var xMaxPoint = axis.maxX; // 最右边的x轴坐标

      ctx.strokeStyle = this.color.referenceLine;

      for (var i = 0; i < YLineLaw.length; i++) {
        // 当前绘制线条的y坐标
        if (YLineLaw[0] > 0) {
          var yLine = (YLineLaw[i] - YLineLaw[0]) / YLineLaw[YLineLaw.length - 1] * (axis.maxY - yMaxPoint) + yMaxPoint;
        } else {
          var str = String((YLineLaw[i] - YLineLaw[0]) / (YLineLaw[0] - YLineLaw[YLineLaw.length - 1]));
          var yLine = Number(str.slice(1)) * (axis.maxY - yMaxPoint) + yMaxPoint;
        }

        ctx.beginPath();
        ctx.moveTo(axis.x, yLine);
        ctx.lineTo(xMaxPoint, yLine);
        ctx.stroke(); // 设置字体内容，以及在画布上的位置

        ctx.font = this.font.yScale;
        ctx.textAlign = 'right';
        ctx.fillStyle = this.color.yScale;
        ctx.fillText(YLineLaw[YLineLaw.length - i - 1], axis.x - 5, yLine + 8);
      } // 写y轴原点的数字（注意，虽然是坐标原点，但这个是y轴的）


      var sortYArr = _toConsumableArray(YLineLaw).sort();

      ctx.font = this.font.yScale;
      ctx.textAlign = 'right';
      ctx.fillStyle = this.color.yScale;

      if (sortYArr[0] > 0) {
        ctx.fillText(0, axis.x - 5, axis.maxY + 8);
      }
    },
    drawData: function drawData(ctx, axis, YLineMax, YLineMin, valueList, dateList) {
      // 绘制数据
      // 折线绘图区域的x轴从x=0开始绘图，绘制的最右边是axis.maxX-20（参考线是-10）
      // y轴是从y=0开始绘制，绘制的最顶部是最顶部参考线的位置(axis.y+20)
      // 参数依次为：绘图对象ctx，坐标轴区域坐标axis，Y轴最大值YLineMax，Y轴最小值YLineMin，Y轴数据列表valueList，X轴数据列表dateList
      var totalX = axis.maxX - axis.x;
      var rect = {
        left: axis.x,
        // 折线绘图区域的left
        top: axis.y + 20,
        // 折线绘图区域的top
        height: axis.maxY - axis.y - 18,
        // 折线绘图区域的bottom
        width: axis.maxX - 20 - axis.x // 折线绘图区域的right

      };
      valueList.map(function (item, index) {
        if (!item) {
          // 判断为空字符时，改为0
          valueList[index] = 0;
        }
      });

      var ySortList = _toConsumableArray(valueList).sort(); // 绘制数据的折线


      ctx.beginPath();
      ctx.strokeStyle = this.color.dataLine;
      ctx.lineWidth = this.lineWidth;

      if (ySortList[0] < 0 && ySortList[ySortList.length - 1] > 0) {
        // 正负数同时存在
        var firstPoint = {
          x: rect.left - 0.5,
          y: rect.top + (1 - (valueList[0] - YLineMin) / (YLineMax - YLineMin)) * rect.height
        };
      } else {
        var firstPoint = {
          x: rect.left - 0.5,
          y: rect.top + (1 - valueList[0] / YLineMax) * rect.height - 1
        };
      }

      ctx.moveTo(firstPoint.x, firstPoint.y); // 使用Set区分时间

      var dateListSet = dateList.map(function (o) {
        return o.slice(0, -3);
      });

      var xList = _toConsumableArray(new Set(dateListSet));

      for (var i = 0; i < dateList.length; i++) {
        var xIndex = xList.findIndex(function (o) {
          return o === dateList[i].slice(0, -3);
        });

        if (i === 0 || dateList[i - 1].slice(0, -3) !== dateList[i].slice(0, -3)) {
          // 画线跟X轴坐标文字
          // 全部负数
          var point = {
            x: totalX / 10 * xIndex + axis.x,
            y: rect.top + valueList[i] / YLineMin * rect.height
          };

          if (ySortList[0] < 0 && ySortList[ySortList.length - 1] > 0) {
            // 正负数同时存在
            point.y = rect.top + (1 - (valueList[i] - YLineMin) / (YLineMax - YLineMin)) * rect.height;
          } else if (YLineMax > 0 && YLineMin > 0) {
            // 全部正数
            point.y = rect.top + (1 - valueList[i] / YLineMax) * rect.height;
          }

          ctx.lineTo(point.x, point.y);
          ctx.font = this.font.xScale;
          ctx.textAlign = 'center';
          ctx.fillStyle = this.color.xScale;
          ctx.fillText(dateList[i].slice(0, -3), point.x, rect.top + rect.height + this.lineWidth * 8);
        } else {
          // 只画线
          // 全部负数
          var point = {
            x: totalX / 10 * xIndex + axis.x + totalX / 10 / 100 * dateList[i].slice(-2),
            y: rect.top + valueList[i] / YLineMin * rect.height
          };

          if (ySortList[0] < 0 && ySortList[ySortList.length - 1] > 0) {
            // 正负数同时存在
            point.y = rect.top + (1 - (valueList[i] - YLineMin) / (YLineMax - YLineMin)) * rect.height;
          } else if (YLineMax > 0 && YLineMin > 0) {
            // 全部正数
            point.y = rect.top + (1 - valueList[i] / YLineMax) * rect.height;
          }

          ctx.lineTo(point.x, point.y);
        }
      }

      ctx.stroke();
    },
    setOption: function setOption(Dom) {
      var valueList = arguments.length > 1 && arguments[1] !== undefined ? arguments[1] : [];
      var dateList = arguments.length > 2 && arguments[2] !== undefined ? arguments[2] : [];
      // 设置数据
      var yList = [],
          xList = [];

      if (valueList.length) {
        yList = valueList;
        this.axisY[Dom.id] = valueList;
      } else {
        yList = this.axisY[Dom.id];
      }

      if (dateList.length) {
        xList = dateList;
        this.axisX[Dom.id] = dateList;
      } else {
        xList = this.axisX[Dom.id];
      }

      var canvas = Dom.getElementsByTagName('canvas')[0];
      var ctx = canvas.getContext('2d'); // 设置canvas的Dom的宽高

      var axis = this.setWidthAndHeight(Dom, yList); // 绘制x、y坐标轴

      this.drawAxis(ctx, axis); // 获得Y轴的最大尺度

      var MaxRectY = this.getMaxY(yList); // 获得Y轴的最小尺度

      var MinRectY = this.getMinY(yList); // 获得y轴划参考线规则

      var YLineLaw = this.getDrawYLineLaw(MaxRectY, MinRectY); // 绘制Y轴参考线

      this.drawYLine(ctx, axis, YLineLaw); // 绘制数据

      this.drawData(ctx, axis, YLineLaw[YLineLaw.length - 1], YLineLaw[0], yList, xList);
    }
  };

  if (!noGlobal) {
    win.tcharts = tcharts;
  }

  return tcharts;
});
