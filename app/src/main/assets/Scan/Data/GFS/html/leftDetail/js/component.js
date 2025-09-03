"use strict";

function _createForOfIteratorHelper(o, allowArrayLike) {
  var it = typeof Symbol !== "undefined" && o[Symbol.iterator] || o["@@iterator"];
  if (!it) {
    if (Array.isArray(o) || (it = _unsupportedIterableToArray(o)) || allowArrayLike && o && typeof o.length === "number") {
      if (it) o = it;
      var i = 0;
      var F = function F() {};
      return {
        s: F,
        n: function n() {
          if (i >= o.length) return {
            done: true
          };
          return {
            done: false,
            value: o[i++]
          };
        },
        e: function e(_e) {
          throw _e;
        },
        f: F
      };
    }
    throw new TypeError("Invalid attempt to iterate non-iterable instance.\nIn order to be iterable, non-array objects must have a [Symbol.iterator]() method.");
  }
  var normalCompletion = true,
    didErr = false,
    err;
  return {
    s: function s() {
      it = it.call(o);
    },
    n: function n() {
      var step = it.next();
      normalCompletion = step.done;
      return step;
    },
    e: function e(_e2) {
      didErr = true;
      err = _e2;
    },
    f: function f() {
      try {
        if (!normalCompletion && it.return != null) it.return();
      } finally {
        if (didErr) throw err;
      }
    }
  };
}

function _toConsumableArray(arr) {
  return _arrayWithoutHoles(arr) || _iterableToArray(arr) || _unsupportedIterableToArray(arr) || _nonIterableSpread();
}

function _nonIterableSpread() {
  throw new TypeError("Invalid attempt to spread non-iterable instance.\nIn order to be iterable, non-array objects must have a [Symbol.iterator]() method.");
}

function _unsupportedIterableToArray(o, minLen) {
  if (!o) return;
  if (typeof o === "string") return _arrayLikeToArray(o, minLen);
  var n = Object.prototype.toString.call(o).slice(8, -1);
  if (n === "Object" && o.constructor) n = o.constructor.name;
  if (n === "Map" || n === "Set") return Array.from(o);
  if (n === "Arguments" || /^(?:Ui|I)nt(?:8|16|32)(?:Clamped)?Array$/.test(n)) return _arrayLikeToArray(o, minLen);
}

function _iterableToArray(iter) {
  if (typeof Symbol !== "undefined" && iter[Symbol.iterator] != null || iter["@@iterator"] != null) return Array.from(iter);
}

function _arrayWithoutHoles(arr) {
  if (Array.isArray(arr)) return _arrayLikeToArray(arr);
}

function _arrayLikeToArray(arr, len) {
  if (len == null || len > arr.length) len = arr.length;
  for (var i = 0, arr2 = new Array(len); i < len; i++) {
    arr2[i] = arr[i];
  }
  return arr2;
}

/**触控消失指令 */
Vue.directive('outside', {
  bind: function bind(el, binding, vnode) {
    function documentHandler(e) {
      if (el === e.target || el.contains(e.target)) {
        return false;
      }
      /* 嵌套弹窗特殊处理 */
      //点击遮罩区域


      if (e.target.className && e.target.className.indexOf('dialog-frame') !== -1) {
        var id = el.id.split('_wrap')[0];

        if (e.target.id != id) {
          return false;
        }
      } //点击内部区域


      var doms = document.querySelectorAll('.dialog-wrap');

      for (var i = 0, n = doms.length; i < n; i++) {
        if (doms[i].contains(e.target)) {
          return false;
        }
      }

      if (binding.expression) {
        binding.value(e);
      }
    }

    if (navigator.appVersion.includes('Windows')) {
      document.addEventListener('click', documentHandler, true);
    } else {
      document.addEventListener('touchstart', documentHandler, true);
    }

    el._vueClickOutside_ = documentHandler;
    el.documentHandler = documentHandler;
  },
  update: function update() {},
  unbind: function unbind(el, binding) {
    if (navigator.appVersion.includes('Windows')) {
      document.removeEventListener('click', el.documentHandler, true);
    } else {
      document.removeEventListener('touchstart', el.documentHandler, true);
    }

    delete el._vueClickOutside_;
  }
});
/**左边顶部标题 */

Vue.component('temTitle', {
  props: ['data_title'],
  data: function data() {
    return {
      titleNum: 59,
      isScroll: false,
      base_title: localStorage.base_title
    };
  },
  mounted: function mounted() {
    var _this = this;

    this.$nextTick(function () {
      _this.getHtmlWidth();
    });
    var timeoutTitle = null;
    window.addEventListener('resize', function () {
      clearTimeout(timeoutTitle);
      timeoutTitle = setTimeout(function () {
        // this.autoMarquee()
        _this.getHtmlWidth();
      }, 100);
    });
  },
  created: function created() { // this.autoMarquee();
  },
  watch: {
    data_title: {
      handler: function handler(newVal, oldVal) {
        var _this2 = this;

        this.isScroll = false;
        this.$nextTick(function () {
          _this2.getHtmlWidth();
        });
      },
      deep: true,
      immediate: true
    }
  },
  methods: {
    /**
     * 获取字符窜字节长度
     * @param {String} str
     */
    getLength: function getLength(str) {
      var realLength = 0;
      var charCode = '';

      for (var i = 0; i < str.length; i++) {
        charCode = str.charCodeAt(i);

        if (charCode >= 0 && charCode <= 128) {
          realLength += 1;
        } else {
          realLength += 2;
        }
      }

      return realLength;
    },

    /**
     *
     */
    getHtmlWidth: function getHtmlWidth() {
      try {
        this.isScroll = false;
        var htmlWidth = document.getElementsByClassName('leftTitle')[0].scrollWidth;
        var divWidth = document.getElementsByClassName('scrollTitle')[0].clientWidth;

        if (divWidth > 61.5) {
          if (htmlWidth > divWidth - 61.5) {
            this.isScroll = true;
          } else {
            this.isScroll = false;
          }
        }
      } catch (err) { //alert(err)
      }
    },

    /**
     * 自动滚动
     */
    autoMarquee: function autoMarquee() {
      if (document.documentElement.clientWidth > 500) {
        this.titleNum = 100;
      } else {
        this.titleNum = 48;
      }
    }
  },
  // <div v-if="getLength(data_title.title) < titleNum" class="font-ellipsis" v-html="data_title.title"></div>
  // <marquee v-else direction="left" behavior="scroll" scrollamount="3" scrolldelay="0" loop="-1" align="absmiddle" v-html="data_title.title">
  //     </marquee>
  template: "\n      <div tem-title class=\"titleBox bold scrollBox scrollTitle\" :style=\"{'font-size': base_title + 'px', 'color': data_title.color}\">\n        <div v-show=\"data_title.subProcess\" class=\"subProcess\"></div>\n        <div v-if='!isScroll' class=\"leftTitle font-ellipsis\" v-html=\"data_title.title\"></div>\n        <marquee v-else direction=\"left\" behavior=\"scroll\" scrollamount=\"3\" scrolldelay=\"0\" loop=\"-1\" align=\"absmiddle\" v-html=\"data_title.title\">\n        </marquee>\n      </div>\n    "
});
/**图片 */

Vue.component('temImg', {
  props: ['data_img', 'globalization'],
  data: function data() {
    return {
      imgFlag: true,
      isLoading: true,
      isOrigin: false,
      imgDom: null
    };
  },
  created: function created() {
    this.setCrossOrigin();
    this.timeout();
  },
  mounted: function mounted() {
    this.imgDom = this.$refs.imgDom;
  },
  methods: {
    setCrossOrigin: function setCrossOrigin() {
      var imgSrc = this.data_img.url;

      if (imgSrc.includes('http://') || imgSrc.includes('https://') || location.href.includes('http')) {
        this.isOrigin = 'anonymous';
      }
    },
    onLoad: function onLoad() {
      var _this3 = this;

      this.$root.reloadListenerScroll();
      this.isLoading = false;

      if (this.isOrigin) {
        this.$nextTick(function () {
          _this3.getBase64Image(_this3.$refs.imgDom);
        });
      }
    },
    onError: function onError() {
      this.imgFlag = false;
      this.isLoading = false;
    },
    timeout: function timeout() {
      var _this4 = this;

      setTimeout(function () {
        if (_this4.isLoading) {
          _this4.imgFlag = false;
          _this4.isLoading = false;
        }
      }, 10000);
    },
    reload: function reload() {
      this.imgFlag = true;
      this.isLoading = true;
      this.timeout();
    },
    showBigImg: function showBigImg() {
      if (this.isOrigin) {
        this.$root.showBigImg(this.$refs.imgDom.src);
      } else {
        console.log('isOrigin is false');
      }
    },
    getBase64Image: function getBase64Image(img) {
      var obj = {};
      var canvas = document.createElement('canvas');
      canvas.width = img.naturalWidth;
      canvas.height = img.naturalHeight;
      var ctx = canvas.getContext('2d');
      ctx.drawImage(img, 0, 0, img.naturalWidth, img.naturalHeight);
      var ext = img.src.substring(img.src.lastIndexOf('.') + 1).toLowerCase();
      var dataURL = canvas.toDataURL('image/' + ext);
      obj[img.src] = dataURL;
      this.$root.setBase64ImageMap(JSON.stringify(obj));
    }
  },
  template: "\n      <div tem-img class=\"imgBox\">\n        <div v-if=\"imgFlag && isLoading\" class=\"loadingImg\"></div>\n        <img \n          ref=\"imgDom\"\n          v-if=\"imgFlag\" \n          v-show=\"imgFlag && !isLoading\" \n          :src=\"data_img.url\"\n          :crossOrigin=\"isOrigin\" \n          :width=\"data_img.width\" \n          :height=\"data_img.height\" \n          @load=\"onLoad\"\n          @error=\"onError\"\n          @click=\"showBigImg\"\n        >\n        <div v-show=\"!imgFlag\" class=\"loadErrImg\"></div>\n        <div v-show=\"!imgFlag\" class=\"greyButton\" @click=\"reload\">{{globalization && globalization.reloadBtnText || 'reload'}}</div>\n      </div>\n    "
});
/**图片列表 */

Vue.component('temImgList', {
  props: ['data_img_list', 'globalization'],
  template: "\n      <div tem-img-list class=\"imgListBox\" :style=\"data_img_list.style\">\n        <tem-img \n          v-for=\"(item, index) in data_img_list.list\" \n          :key=\"index\"\n          :data_img=\"item\" \n          :globalization=\"globalization\"\n        ></tem-img>\n      </div>\n    "
});
/**H1标题 */

Vue.component('temH1', {
  props: ['data_h1'],
  data: function data() {
    return {
      base_body: localStorage.base_body
    };
  },
  template: "\n      <div tem-h1 class=\"titleH1 bold\" :style=\"{'font-size': parseInt(base_body) + 1 + 'px', 'color': data_h1.color}\">\n        <span v-html=\"data_h1.title\"></span>\n        <span v-if=\"data_h1.title2\" :style=\"{'color': data_h1.title2Color}\" v-html=\"data_h1.title2\"></span>\n      </div>\n    "
});
/**text列表 */

Vue.component('temText', {
  props: ['data_text'],
  data: function data() {
    return {
      base_body: localStorage.base_body
    };
  },
  methods: {
    setUrlColor: function setUrlColor(event) {
      var target = event.target;

      if (target.children.length) {
        target.children[0].classList.add('actived');
      } else {
        target.parentElement.children[0].classList.add('actived');
      }
    },
    setRightTabs: function setRightTabs(item, event) {
      this.setUrlColor(event);
      this.$root.setRightTabs(item.urlFile);
    },
    goShoppingApp: function goShoppingApp(item, event) {
      this.setUrlColor(event);
      this.$root.goShoppingApp(item.urlFile);
    },
    goRemoteDiagnosis: function goRemoteDiagnosis(item, event) {
      this.setUrlColor(event);
      this.$root.goRemoteDiagnosis(item.urlFile);
    },
    goHttpUrl: function goHttpUrl(item, event) {
      this.setUrlColor(event);
      this.$root.goHttpUrl(item.urlFile);
    },
    addStatusTree: function addStatusTree(item, event) {
      this.setUrlColor(event);
      this.$root.addStatusTree(item.urlFile);
    }
  },
  template: "\n      <div tem-text class=\"textBox\">\n        <span \n          v-for=\"(item, index) in data_text\" \n          :key=\"index\"\n          class=\"textItem\"\n          :class=\"{\n            'isRightCenter': item.type === 'rightCenter',\n            'rightTabs': item.type === 'rightTabs',\n            'shopping': item.type === 'shopping',\n            'remote': item.type === 'remote',\n            'httpUrl': item.type === 'httpUrl',\n            'addTree': item.type === 'addTree',\n          }\"\n          :style=\"item.type === 'addTree' ? {'font-size': base_body + 'px'} : ''\"\n        >\n          <template v-if=\"item.type === 'rightCenter'\">\n            <span v-html=\"item.text\" :style=\"{'color': item.textColor}\"></span>\n            <span class=\"flexC\" @click=\"setRightTabs(item)\">\n              <span class=\"icon\"></span>\n            </span>\n          </template>\n          <template v-else-if=\"item.type === 'rightTabs'\">\n            <span v-html=\"item.text\" :style=\"{'color': item.textColor}\"></span>\n            <span class=\"url\" @click=\"setRightTabs(item, $event)\">\n              <span class=\"urlColorSpan\" v-html=\"item.url\" ></span>\n              <span class=\"icon\"></span>\n            </span>\n          </template>\n          <template v-else-if=\"item.type === 'shopping'\">\n            <span v-html=\"item.text\" :style=\"{'color': item.textColor}\"></span>\n            <span class=\"url\" @click=\"goShoppingApp(item, $event)\">\n              <span class=\"urlColorSpan\" v-html=\"item.url\" ></span>\n              <span class=\"icon\"></span>\n            </span>\n          </template>\n          <template v-else-if=\"item.type === 'remote'\">\n            <span v-html=\"item.text\" :style=\"{'color': item.textColor}\"></span>\n            <span class=\"url\" @click=\"goRemoteDiagnosis(item, $event)\">\n              <span class=\"urlColorSpan\" v-html=\"item.url\" ></span>\n              <span class=\"icon\"></span>\n            </span>\n          </template>\n          <template v-else-if=\"item.type === 'httpUrl'\">\n            <span v-html=\"item.text\" :style=\"{'color': item.textColor}\"></span>\n            <span class=\"url\" @click=\"goHttpUrl(item, $event)\">\n              <span class=\"urlColorSpan\" v-html=\"item.url\" ></span>\n              <span class=\"icon\"></span>\n            </span>\n          </template>\n          <template v-else-if=\"item.type === 'addTree'\">\n            <span v-html=\"item.text\" :style=\"{'color': item.textColor}\"></span>\n            <span class=\"url\" @click=\"addStatusTree(item, $event)\">\n              <span class=\"urlColorSpan\" v-html=\"item.url\" ></span>\n              <span class=\"icon\"></span>\n            </span>\n          </template>\n          <template v-else>\n            <span v-html=\"item.text\" :style=\"{'color': item.textColor}\"></span>\n          </template>\n        </span>\n      </div>\n    "
});
/**ul列表 */

Vue.component('temUl', {
  props: ['data_ul'],
  data: function data() {
    return {
      base_body: localStorage.base_body
    };
  },
  template: "\n      <ul tem-ul class=\"ulBox\">\n        <li \n          v-for=\"(item, index) in data_ul.list\" \n          :key=\"index\" \n          class=\"ulLi\" \n          :style=\"{\n            'font-size': data_ul.fontSize ? data_ul.fontSize + 'px' : parseInt(base_body) + 'px',\n            'line-height': data_ul.fontSize ? data_ul.fontSize + 4 + 'px' : parseInt(base_body) + 4 + 'px',\n            'font-style': data_ul.isItalic ? 'italic' : '',\n            'color': data_ul.textColor\n          }\"\n        >\n          <div class=\"numBox\" :class=\"{'isOl': data_ul.isOl, 'notSort': data_ul.notSort}\">\n            <div class=\"ulSort\">\xB7</div>\n            <div class=\"olSort\">{{item.num}}.</div>\n          </div>\n          <tem-text :data_text=\"item.textList\" />\n        </li>\n      </ul>\n    "
});
/**table表格 */

Vue.component('temTable', {
  props: ['data_table', 'echart_text_index', 'ispc'],
  data: function data() {
    return {
      echartTable: [],
      isShowLoading: true,
      trIndex: 3,
      echartValueType: 'enum',
      // 数值类型number-数字、enum-枚举
      base_body: localStorage.base_body,
      tableMaxCol: 1 // table表格显示出的最大列数

    };
  },
  mounted: function mounted() {
    // this.setWindowEchartTable();
    this.setColAlign(); // 设置列的对齐方式

    this.setMultipleChecked();
  },
  watch: {
    data_table: {
      handler: function handler(newV, oldV) {
        if (Array.isArray(newV.trList)) {
          if (Array.isArray(this.echartTable)) {
            if (newV.trList.length !== this.echartTable.length) {
              this.echartTable = JSON.parse(JSON.stringify(newV.trList));

              if (newV.hasEchart) {
                window['echartTable' + newV.id] = this.echartTable;
              }
            }
          } else {
            this.echartTable = JSON.parse(JSON.stringify(newV.trList));

            if (newV.hasEchart) {
              window['echartTable' + newV.id] = this.echartTable;
            }
          }
        }
      },
      deep: true
    }
  },
  methods: {
    /**
     * 设置windowTable
     */
    setWindowEchartTable: function setWindowEchartTable() {
      this.echartTable = JSON.parse(JSON.stringify(this.data_table.trList));

      if (this.data_table.hasEchart) {
        window['echartTable' + this.data_table.id] = this.echartTable;
      }
    },

    /**
     * 跳转右边栏tabs
     * @param {*} file
     */
    setRightTabs: function setRightTabs(file) {
      this.$root.setRightTabs(file);
    },

    /**
     * 打开弹窗
     * @param {String} type
     * @param {String} longText
     */
    openDialog: function openDialog(type, longText) {
      this.$root.openDialog(type, longText);
    },

    /**
     * 展开图表
     * @param {*} trIndex
     * @param {*} tdIndex
     */
    openEchart: function openEchart(trIndex, tdIndex) {
      try {
        var arr = this.echartTable;
        this.isShowLoading = false;

        if (arr[trIndex][tdIndex].echartIcon === 'off') {
          arr[trIndex][tdIndex].echartIcon = 'open';
          arr[trIndex + 1][0].echart.show = false;
        } else {
          arr[trIndex][tdIndex].echartIcon = 'off';
          arr[trIndex + 1][0].echart.show = true;

          if (this.ispc) {
            this.$root.setEchartPc(); // PC调用
          }
        }

        this.$root.openEchart();
      } catch (error) {
        console.error('leftDetail__openEchart__', error);
      }
    },

    /**
     * 设置列对齐方式
     * 
     */
    setColAlign: function setColAlign() {
      var arr = document.querySelectorAll("#".concat(this.data_table.id, " table tr")); // 选中所有的行

      if (this.data_table.tdAlignCol) {
        this.data_table.tdAlignCol.forEach(function (alingItem) {
          // 遍历配置里的列对齐方式
          for (var i = 0; i < arr.length; i++) {
            var trItem = arr[i]
            var alignTd = trItem.getElementsByTagName('td')[alingItem.colNum - 1]; // 获取到 每一行中行中对应列的所有 td

            if (alignTd) {
              // 文本的对齐方式
              if (alignTd.getElementsByClassName('text')[0]) {
                alignTd.getElementsByClassName('text')[0].style.textAlign = alingItem.align;
              } // 单选框的对齐方式


              if (alingItem.select && alignTd.getElementsByClassName('selectBtn')[0]) {
                alignTd.getElementsByClassName('selectBtn')[0].style.textAlign = alingItem.align;
              } // 多选框的对齐方式


              if (alingItem.multiple && alignTd.getElementsByClassName('multipleSelectBtn')[0]) {
                alignTd.getElementsByClassName('multipleSelectBtn')[0].style.textAlign = alingItem.align;
              }
            }
          };
        });
      }
    },

    /**
     * 多选列设置选中哪几行
     */
    setMultipleChecked: function setMultipleChecked() {
      var _this5 = this;

      var arr = document.querySelectorAll("#".concat(this.data_table.id, " table tr")); // 选中所有的行

      for (var i = 0; i < arr.length; i++) {
        var trItem = arr[i]
        var multipleSelect = trItem.querySelector('.multipleSelectBtn'); // 获取到 每一行中的多选框

        if (multipleSelect && _this5.data_table.checkedRow && _this5.data_table.checkedRow.length > 0) {
          _this5.data_table.checkedRow.forEach(function (rowNum) {
            if (rowNum == j) {
              multipleSelect.getElementsByTagName('input')[0].checked = true;
            }
          });
        }
      };
    },

    /**
     * 获取 table 最长行的 colspan，保证单个 td 的 calspan 不超出 table
     */
    getLongestTr: function getLongestTr() {
      try {
        var longestTrArr = [];

        var arr = _toConsumableArray(document.querySelectorAll("#".concat(this.data_table.id, " table tr"))).filter(function (item) {
          // 选中所有高度不为 0 的行
          return item.getBoundingClientRect().height != 0;
        });

        arr.forEach(function (item) {
          var noneEl = _toConsumableArray(item.querySelectorAll('td')).filter(function (item) {
            // 选中所有显示的 td
            return item.style.display !== 'none';
          });

          longestTrArr.push(noneEl.length);
        }); // 获取 colspan 的最大长度

        this.tableMaxCol = longestTrArr.reduce(function (x, y) {
          return x > y ? x : y;
        });
      } catch (e) {
        console.log(e);
      }
    },
    // 点击单选框，将行号传递给 安卓端
    noticeIndex: function noticeIndex(tId, index) {
      var obj = {
        tableId: tId,
        checkedRow: [index]
      };

      if (this.ispc) {
        try {
          if (window.chrome.webview) {
            var json3 = {
              message: 36,
              args: obj
            };
            window.chrome.webview.postMessage(json3);
          }
        } catch (e) {
          console.log(e);
        }
      } else {
        var json = JSON.stringify(obj);
        window.AutelJniCall.SetParam('tableSel', json);
      }

      console.log('将行号传递给安卓：' + index);
    },
    // 将多选的行号传递给安卓
    noticeMultipleChecked: function noticeMultipleChecked(tId) {
      var multipleCheckedArr = [];
      var arr = document.querySelectorAll("#".concat(this.data_table.id, " table tr")); // 选中所有的行

      arr.forEach(function (trItem, j) {
        var multipleSelect = trItem.querySelector('.multipleSelectBtn'); // 获取到 每一行中的多选框

        if (multipleSelect && multipleSelect.getElementsByTagName('input')[0] && multipleSelect.getElementsByTagName('input')[0].checked) {
          multipleCheckedArr.push(j);
        }
      });
      var obj = {
        tableId: tId,
        checkedRow: multipleCheckedArr
      };

      if (this.ispc) {
        try {
          if (window.chrome.webview) {
            var json3 = {
              message: 36,
              args: obj
            };
            window.chrome.webview.postMessage(json3);
          }
        } catch (e) {
          console.log(e);
        }
      } else {
        var json = JSON.stringify(obj);
        window.AutelJniCall.SetParam('tableSel', json);
      }

      console.log('将行号传递给安卓：' + multipleCheckedArr);
    },
    isShowJudge: function isShowJudge(arr, type, x) {
      var control = false;

      if (arr) {
        for (var i = 0; i < arr.length; i++) {
          if (arr[i][type]) {
            if (arr[i].colNum - 1 === x) {
              control = true;
            }
          }
        }
      } else {
        control = false;
      }

      return control;
    },
    objMerge: function objMerge(obj, id) {
      obj.id = id;
      return obj;
    }
  },
  template: "\n    <div tem-table class=\"tableBox\" :id=\"data_table.id\" >\n      <div \n        v-if=\"!data_table.bottomtitle && (data_table.title || data_table.title2)\" \n        class=\"tableTitle bold\" \n        :style=\"{'font-size': data_table.titleFontSize ? data_table.titleFontSize : parseInt(base_body) + 1 + 'px'}\" \n      >\n        <span v-html=\"data_table.title\"></span>\n        <span \n          v-if=\"data_table.title2\" \n          v-html=\"data_table.title2\"\n          class=\"title2\" \n          :style=\"{'font-size': data_table.title2FontSize ? data_table.title2FontSize : parseInt(base_body) + 1 + 'px', 'color': data_table.title2Color}\"\n        ></span>\n        <span v-if=\"data_table.title2Detail\" class=\"title2Detail\" :style=\"{'font-size': parseInt(base_body) + 1 + 'px'}\"   v-html=\"data_table.title2Detail\"></span>\n      </div>\n      <table class=\"borderLeft borderBottom\" style=\"box-sizing: border-box;\"> \n        <tr v-for=\"(trItem, i) in data_table.trList\" :key=\"i\">\n          <td v-for=\"(tdItem, j) in trItem\" :key=\"j\"\n            :colspan=\"tdItem.colspan ? tdItem.colspan : 1\"\n            class=\"borderTop borderRight\" \n            :class=\"{\n              'isTh ': tdItem.isTh, \n              'bold': tdItem.isTh, \n              'hasLongText': tdItem.longText, \n              'hasFile': tdItem.file, \n              'hasEchartIcon': tdItem.echartIcon\n            }\"\n            :style=\"{\n              'width': tdItem.width ? tdItem.width : tdItem.echart ? '100%' : '',\n              'display': tdItem.width === '0%' ? 'none' : 'table-cell',\n              'font-size': parseInt(base_body) + 1 + 'px',\n              'margin-bottom': i !== 0 && isShowJudge(data_table.tdAlignCol, 'select', j) ?  '5px' : '0px' ,\n            }\"\n          >\n           <div \n              class=\"selectBtn\" \n              v-if=\"i !== 0 && isShowJudge(data_table.tdAlignCol, 'select', j)\"\n              >\n                  <input type=\"radio\" :checked=\"data_table.checkedRow && data_table.checkedRow[0] == i\" :name=\"data_table.id\" id=\"\" @change=\"noticeIndex(data_table.id, i)\">\n              </div>\n              <div \n                  class=\"multipleSelectBtn\" \n                  v-else-if=\"i !== 0 && isShowJudge(data_table.tdAlignCol, 'multiple', j)\"\n              >\n                  <input type=\"checkbox\" :name=\"data_table.id\" id=\"\" @change=\"noticeMultipleChecked(data_table.id)\">\n              </div>\n            <div v-else-if=\"tdItem.type == 1\" style=\"margin-bottom:5px\">\n              <tem-drop-down :data_drop_down=\"objMerge(tdItem.data, tdItem.id)\" :ispc=\"ispc\" :tableId=\"data_table.id\" />\n            </div>\n            <div v-else-if=\"tdItem.type == 2\">\n              <tem-measured-input  :data_measured_input=\"objMerge(tdItem.data, tdItem.id)\" :ispc=\"ispc\" :tableId=\"data_table.id\"/>\n            </div>\n            <div v-else-if=\"tdItem.icon\" class=\"flexC\">\n              <img width=\"20px\" height=\"20px\" :src=\"tdItem.icon\">   \n            </div>\n            <div v-else-if=\"tdItem.echart\" v-show=\"echartTable.length && echartTable[i][0].echart.show\">\n              <div :id=\"'echart' + data_table.id + i\" style=\"width: calc(100vw - 58px); height: 140px;\"></div>\n              <div tem-img class=\"imgBox\" v-show=\"isShowLoading\">\n                <div class=\"loadingImg\"></div>\n              </div>\n            </div>  \n            <div v-else>\n              <div \n                v-if=\"Array.isArray(tdItem.text)\" \n                class=\"text tableText\" \n                :style=\"{\n                  'color': tdItem.color, \n                  'text-align': data_table.tdAlign ? data_table.tdAlign : 'center'}\"\n                  v-html=\"tdItem.text[echart_text_index]\"\n              ></div>\n              <div \n                v-else class=\"text tableText\" \n                :style=\"{\n                  'color': tdItem.color, \n                  'text-align': data_table.tdAlign ? data_table.tdAlign : 'center'\n                }\" \n                v-html=\"tdItem.text\"\n              ></div>\n              <div \n                class=\"img\" \n                :class=\"{\n                  longTextImg: tdItem.longText && tdItem.file\n                }\"\n                @click=\"openDialog('longText', tdItem.longText)\"\n              ></div>\n              <div \n                v-if=\"tdItem.longText && !tdItem.file\" \n                class=\"img\" \n                @click=\"openDialog('longText', tdItem.longText)\"\n              ></div>\n              <div \n                v-else-if=\"tdItem.echartIcon && tdItem.echartIcon !== 'none'\" \n                v-show=\"data_table.trList[i] && data_table.trList[i][data_table.echartValueIndex].text\" \n                class=\"img echartIcon\"\n                :class=\"{\n                  'echartIconOff': echartTable.length && echartTable[i][data_table.echartIconIndex].echartIcon === 'off'\n                }\" \n                @click=\"openEchart(i, j)\"\n              ></div>\n              <div v-else class=\"img\" @click=\"setRightTabs(tdItem.file)\"></div>\n            </div>\n          </td>\n        </tr>\n      </table>\n      <div \n        v-if=\"data_table.bottomtitle && (data_table.title || data_table.title2)\" \n        class=\"tableTitle bold\" \n        :style=\"{'font-size': data_table.titleFontSize ? data_table.titleFontSize : parseInt(base_body) + 1 + 'px'}\"\n      >\n        <span v-html=\"data_table.title\"></span>\n        <span \n          v-if=\"data_table.title2\" \n          v-html=\"data_table.title2\"\n          class=\"title2\" \n          :style=\"{'font-size':  data_table.title2FontSize ? data_table.title2FontSize : parseInt(base_body) + 1 + 'px', 'color': data_table.title2Color}\"\n        ></span>\n        <span v-if=\"data_table.title2Detail\" class=\"title2Detail\" :style=\"{'font-size': parseInt(base_body) + 1 + 'px'}\" v-html=\"data_table.title2Detail\"></span>\n      </div>\n    </div>\n  "
});
/**dtc故障码选择 */

Vue.component('temDtcSelect', {
  props: ['data_dtc_select'],
  data: function data() {
    return {
      base_body: localStorage.base_body
    };
  },
  mounted: function mounted() {
    var selectList = [];
    this.data_dtc_select.list.forEach(function (element) {
      if (element.checked) {
        selectList.push(element);
      }
    });
    localStorage.addView = JSON.stringify(selectList);
  },
  methods: {
    changeDtc: function changeDtc(item, list, multiple) {
      this.$root.changeDtc(item, list, multiple);
    }
  },
  template: "\n      <div tem-dtc-select class=\"dtcSelectBox borderBottom\">\n        <div class=\"title bold\" :style=\"{'font-size': parseInt(base_body) + 2 + 'px'}\">\n          <span v-html=\"data_dtc_select.title\"></span>\n        </div>\n        <ul class=\"dtcSelectUl\">\n          <li v-for=\"(item, index) in data_dtc_select.list\" :key=\"index\"\n            class=\"dtcSelectLi borderTop\"\n            :class=\"{'finish': item.finish}\"\n            @click=\"changeDtc(item, data_dtc_select.list, data_dtc_select.multiple)\"\n          >\n            <div class=\"select\">\n              <div class=\"checkbox\" :class=\"{'checked': item.checked}\" :changeDtcItem=\"JSON.stringify(item)\"></div>\n            </div>\n            <ul class=\"dtcUl\">\n              <li v-for=\"(it, i) in item.list\" :key=\"i+'dtc'\" class=\"dtcLi\" :class=\"{'noDtc': !it.dtc}\">\n                <div v-show=\"it.dtc\" class=\"dtc bold\" :style=\"{'font-size': parseInt(base_body) + 2 + 'px'}\" :class=\"{'marginTop': i > 0}\" v-html=\"it.dtc\"></div>\n                <div class=\"text\" :style=\"{'font-size': it.dtc ? base_body + 'px' : parseInt(base_body) + 2 + 'px'}\" v-html=\"it.text\"></div>\n              </li>\n            </ul>\n          </li>\n        </ul>\n      </div>\n    "
});
/**tips按键说明 */

Vue.component('temBtnTips', {
  props: ['data_btn_tips'],
  data: function data() {
    return {
      base_body: localStorage.base_body
    };
  },
  template: "\n      <div tem-btn-tips class=\"btnTipsBase btnExplainBox\" :class=\"{'canTips': data_btn_tips.canTips}\">\n        <div class=\"title bold\" :style=\"{'font-size': parseInt(base_body) + 2 + 'px'}\" v-html=\"data_btn_tips.title\"></div>\n        <ul>\n          <li v-for=\"(item, index) in data_btn_tips.list\" :key=\"index\" class=\"btnTipsLi\" :class=\"{'lastLi': index === data_btn_tips.list.length - 1}\">\n            <div>\n              <div class=\"btn bold\" :style=\"{'font-size': parseInt(base_body) - 1 + 'px'}\">{{item.btn}}</div>\n            </div>\n            <div class=\"text\" :style=\"{'font-size': base_body + 'px'}\" v-html=\"item.text\"></div>\n          </li>\n        </ul>\n        <div class=\"tragger\"></div>\n      </div>\n    "
});
/**end结束 */

Vue.component('temEndDiv', {
  props: ['data_end_div'],
  data: function data() {
    return {
      base_body: localStorage.base_body
    };
  },
  template: "\n      <div tem-end-div class=\"endDivBox\">\n        <ul class=\"endUl\">\n          <li v-for=\"(item, index) in data_end_div.list\" :key=\"index\" class=\"endLi borderBottom\" v-show=\"item.textObj\">\n            <div class=\"title\" :style=\"{'font-size': base_body + 'px'}\" >\n              <span>\u2022</span>{{item.title}}\n            </div>\n            <tem-text :data_text=\"item.textObj\" />\n          </li>\n        </ul>\n        <div class=\"problemBox\">\n          <temBtnTips v-if=\"data_end_div.problem && !data_end_div.problem.hidden\" :data_btn_tips=\"data_end_div.problem\" />\n        </div>\n      </div>\n    "
});
/**弹窗 */

Vue.component('temDialog', {
  props: ['data_dialog'],
  data: function data() {
    return {
      base_body: localStorage.base_body
    };
  },
  methods: {
    closeDialog: function closeDialog() {
      this.$root.closeDialog();
    }
  },
  template: "\n      <transition name='fade'>\n        <div tem-dialog v-show=\"data_dialog.show\" class=\"dialogBox\">\n          <div v-show=\"data_dialog.show\" class=\"dialogWrap\" v-outside=\"closeDialog\">\n            <div class=\"titleBox\">\n              <div class=\"title bold font-ellipsis\" :style=\"{'font-size': parseInt(base_body) + 4 + 'px'}\" v-html=\"data_dialog.title\"></div>\n              <div class=\"close\" @click=\"closeDialog\"></div>\n            </div>\n            <div class=\"contentBox\">\n              <div class=\"content\">\n                <template v-if=\"data_dialog.type === 'longText'\">\n                  <div class=\"longText\" :style=\"{'font-size': base_body + 'px'}\" v-html=\"data_dialog.longText\"></div>\n                </template>\n                <template v-else>\n                  <div>\u53E6\u4E00\u79CD\u5F39\u7A97</div>\n                </template>\n              </div>\n              <div class=\"btnBox\" :class=\"{'between': data_dialog.type !== 'longText'}\">\n                <template v-if=\"data_dialog.type === 'longText'\">\n                  <div class=\"btn blue86\" :style=\"{'font-size': parseInt(base_body) + 2 + 'px'}\" @click=\"closeDialog\">OK</div>\n                </template>\n                <template v-else>\n                  <div class=\"btn grey86\" :style=\"{'font-size': parseInt(base_body) + 2 + 'px'}\" @click=\"closeDialog\">Cancel</div>\n                  <div class=\"btn blue86\" :style=\"{'font-size': parseInt(base_body) + 2 + 'px'}\" @click=\"closeDialog\">OK</div>\n                </template>\n              </div>\n            </div>\n          </div>\n        </div>\n      </transition>\n    "
});
/**warning警告框 */

Vue.component('temWarning', {
  props: ['data_warning'],
  data: function data() {
    return {
      base_body: localStorage.base_body
    };
  },
  template: "\n      <div tem-warning class=\"temWarningBox\" \n        :class=\"{'caution': data_warning.type === 'caution', 'note': data_warning.type === 'note'}\"\n        :style=\"{'font-size': base_body + 'px'}\">\n        <div v-if=\"Array.isArray(data_warning.text)\">\n          <div class=\"titleBox bold\" :style=\"{'font-size': parseInt(base_body) + 2 + 'px'}\">\n            <span class=\"icon\"></span>\n            <span>{{data_warning.title}}</span>\n          </div>\n          <ul class=\"text isUl\" :style=\"{'font-size': base_body + 'px'}\" >\n            <li class=\"isLi\" v-for=\"(item, index) in data_warning.text\" :key=\"index\">\n              <div class=\"num\">{{item.num}}</div>\n              <div class=\"detail\" v-html=\"item.detail\"></div>\n            </li>\n          </ul>\n        </div>\n        <div v-else class=\"isOnly\">\n          <span class=\"titleBox bold\" :style=\"{'font-size': parseInt(base_body) + 2 + 'px'}\">\n            <span class=\"icon\"></span>\n            <span>{{data_warning.title}}</span>\n          </span>\n          <span class=\"text\" :style=\"{'font-size': base_body + 'px'}\" v-html=\"data_warning.text\"></span>\n        </div>\n      </div>\n    "
});
/**notices通知框 */

Vue.component('temNotices', {
  props: ['data_notices'],
  data: function data() {
    return {
      base_body: localStorage.base_body
    };
  },
  template: "\n      <div tem-notices class=\"temNoticesBox\">\n        <div class=\"title bold\" :style=\"{'font-size': parseInt(base_body) + 2 + 'px'}\">{{data_notices.title}}</div>\n        <ul class=\"noticesUl\">\n          <li class=\"noticesLi flex\" v-for=\"(item, index) in data_notices.list\" :key=\"index\">\n            <div v-show=\"!item.hideSpot\" class=\"spot\">\u2022</div>\n            <div class=\"text\" :style=\"{'color': item.color ,'font-size': parseInt(base_body) + 2 + 'px'}\" v-html=\"item.text\"></div>\n          </li>\n        </ul>\n      </div>\n    "
});
/**进度条 */

Vue.component('temProgressBar', {
  props: ['data_progress_bar'],
  data: function data() {
    return {
      propor: '',
      base_body: localStorage.base_body
    };
  },
  watch: {
    data_progress_bar: {
      handler: function handler(newVal, oldVal) {
        this.setPropor(newVal, oldVal);
      },
      immediate: true,
      deep: true
    }
  },
  methods: {
    setPropor: function setPropor(newVal, oldVal) {
      if (parseInt(newVal.proportion) === 0) {
        this.propor = 0;
        return;
      }

      if (newVal.proportion) {
        this.propor = parseInt(newVal.proportion) / 100 > 0.06 ? newVal.proportion : '6%';
      } else {
        this.propor = parseInt(newVal.num) / parseInt(newVal.total) > 0.06 ? parseInt(newVal.num) / parseInt(newVal.total) * 100 + '%' : '6%';
      }
    }
  },
  template: "\n      <div tem-progress-bar class=\"progressBarBox\" :style=\"{'font-size': parseInt(base_body) + 4 + 'px'}\">\n        <div class=\"parent\">\n          <div class=\"child\" :data_id=\"data_progress_bar.id\" :style=\"{'width': propor}\"></div>\n        </div>\n        <div class=\"numBox\">\n          <span class=\"num\">{{data_progress_bar.num}}</span>\n          <span v-show=\"data_progress_bar.num && data_progress_bar.total\">/</span>\n          <span class=\"total\">{{data_progress_bar.total}}</span>\n        </div>\n      </div>\n    "
});
/**进度条2 */

Vue.component('temMovingProgressBar', {
  props: ['data_progress_bar'],
  data: function data() {
    return {
      propor: 0,
      timer: null,
      direction: true,
      base_body: localStorage.base_body
    };
  },
  mounted: function mounted() {
    var _this6 = this;

    this.timer = setInterval(function () {
      if (_this6.direction) {
        if (_this6.propor + 1 >= 83) {
          _this6.direction = false;
        } else {
          _this6.propor = _this6.propor + 1;
        }
      } else {
        if (_this6.propor - 1 < 0) {
          _this6.direction = true;
        } else {
          _this6.propor = _this6.propor - 1;
        }
      }
    }, 10);
  },
  beforeDestroy: function beforeDestroy() {
    clearInterval(this.timer);
    this.timer = null;
  },
  template: "\n      <div tem-moving-progress-bar class=\"progressBarBox\" :style=\"{'font-size': parseInt(base_body) + 4 + 'px'}\">\n        <div class=\"parent\">\n          <div class=\"child\" :data_id=\"data_progress_bar.id\" :style=\"{'left': propor + '%'}\"></div>\n        </div>\n        <div class=\"numBox\">\n          <span class=\"num\">{{data_progress_bar.num}}</span>\n          <span v-show=\"data_progress_bar.num && data_progress_bar.total\">/</span>\n          <span class=\"total\">{{data_progress_bar.total}}</span>\n        </div>\n      </div>\n    "
});
/**获取测量值 */

Vue.component('temMeasuredInput', {
  props: ['data_measured_input', 'ispc', 'tableId'],
  data: function data() {
    return {
      value: '',
      base_body: localStorage.base_body
    };
  },
  mounted: function mounted() {
    this.value = this.data_measured_input.value;
    console.log('data_measured_input', this.data_measured_input);
  },
  // 当 data_measured_input 中有值改变时，更新 value
  updated: function updated() {
    // 如果调用了 setMeasured 这个方法，才通过 update 进行更新，否则不进行下面的逻辑
    if (JSON.parse(localStorage[this.data_measured_input.id]).flag) {
      this.value = this.data_measured_input.value;
    }
  },
  methods: {
    /**
     * 转义符换成普通字符
     * @param {*} str 
     * @returns 
     */
    escape2Html: function escape2Html(str) {
      var arrEntities = {
        'lt': '<',
        'gt': '>',
        'nbsp': ' ',
        'amp': '&',
        'quot': '"'
      };
      return str.replace(/&(lt|gt|nbsp|amp|quot);/ig, function (all, t) {
        return arrEntities[t];
      });
    },

    /**-
     * 获取测量值
     * * @param {*} id
     */
    getMeasured: function getMeasured(id) {
      if (this.data_measured_input.btnStatus === 'disenable') {
        return;
      }

      this.$root.getMeasured(id);
    },

    /**
     * 通知测量值
     * * @param {*} id
     */
    notifyMeasuredVal: function notifyMeasuredVal() {
      var obj = {
        id: this.data_measured_input.id,
        value: this.value
      };

      if (this.tableId) {
        // localStorage.tableSelectVal = localStorage.tableSelectVal ? localStorage.tableSelectVal : ''
        // console.log('localStorage.tableSelectVal',localStorage.tableSelectVal)
        // var tableSelectList = []
        // console.log('111')
        // if(localStorage.tableSelectVal) tableSelectList = JSON.parse(localStorage.tableSelectVal)
        // let isTableExist = tableSelectList.filter(item => {return item.tableId == this.tableId}).length !== 0
        // if(isTableExist){
        //   let selectItem = tableSelectList.filter(item => {return item.tableId == this.tableId})[0].selectItem.filter(item => { return item.id == this.data_measured_input.id })
        //   if(selectItem.length == 0){
        //     tableSelectList = tableSelectList.map(item => {
        //       if(item.tableId == this.tableId ){
        //         item.selectItem.push(obj)
        //       }
        //       return item
        //     })
        //   }else{
        //     tableSelectList = tableSelectList.map(item => {
        //       if(item.tableId == this.tableId ){
        //         item.selectItem = item.selectItem.map(v =>{
        //           if(v.id === this.data_measured_input.id){
        //             v = obj
        //           }
        //           return v
        //         })
        //       }
        //       return item
        //     })
        //   }
        // }else{
        //   tableSelectList.push({
        //     tableId:this.tableId,
        //     selectItem:[obj]
        //   })
        // }
        obj.tableId = this.tableId;
        obj.type = 2;
        var json = JSON.stringify(obj); // localStorage.tableSelectVal = ''
        // localStorage.tableSelectVal = json

        if (this.ispc) {
          try {
            if (window.chrome.webview) {
              window.chrome.webview.postMessage(obj);
            }
          } catch (e) {
            console.log(e);
          }
        } else {
          window.AutelJniCall.SetParam('tableVal', json);
        }
      } else {
        if (navigator.appVersion.includes('Windows')) {
          try {
            var json3 = {
              message: 32,
              args: {
                id: this.data_measured_input.id,
                val: this.value
              }
            };

            if (window.chrome.webview) {
              window.chrome.webview.postMessage(json3);
            }
          } catch (e) {
            console.log(e);
          }
        } else {
          // if(this.value) {
          //   window.AutelJniCall.SetParam('notifyMeasuredVal', JSON.stringify(obj))
          // }
          window.AutelJniCall.SetParam('notifyMeasuredVal', JSON.stringify(obj));
        }
      }
    },

    /**
     * 输入框文本高度自适应
     * @param {*} e 
     */
    getTextHeight: function getTextHeight(e) {
      // 标记这个 meatureInput 组件是通过 输入 来改变内容的
      localStorage[this.data_measured_input.id] = JSON.stringify({
        id: this.data_measured_input.id,
        flag: false // 没有调用 setMeasured 

      });
      var textDom = document.getElementById(this.data_measured_input.id);
      textDom.style.height = '38px';
      textDom.style.height = e.target.scrollHeight + 2 + 'px';
    }
  },
  watch: {
    "data_measured_input.value": {
      handler: function handler(newVal, oldVal) {
        this.value = newVal;
      },
      immediate: true,
      deep: true
    },
    value: {
      handler: function handler(newVal, oldVal) {
        var _this7 = this;

        // console.log('oldVal', oldVal)
        // console.log('newVal', newVal)
        console.log(newVal);

        if (oldVal == newVal) {
          return;
        } // 将带有 html 字符的进行转义


        var htmlNewVal = this.escape2Html(newVal);
        var result = htmlNewVal;
        console.log(this.data_measured_input); // 当 value 改变时 强制触发 textarea 的 input 事件

        var evt = document.createEvent('UIEvents');
        evt.initUIEvent('input', true, true);
        setTimeout(function () {
          document.getElementById(_this7.data_measured_input.id).dispatchEvent(evt);
        }, 0); // 开始校验input值
        // 校验长度

        if (this.data_measured_input.maxLength && typeof this.data_measured_input.maxLength == 'number') {
          if (this.value.length > this.data_measured_input.maxLength) {
            console.warn('超过最大长度', newVal, oldVal);
            this.value = oldVal;
            return;
          }
        } // 不用自动转换的情况


        if (!this.data_measured_input.regType || this.data_measured_input.regType == 0) {
          // reg是数组的情况
          if (this.data_measured_input.reg && this.data_measured_input.reg instanceof Array && this.data_measured_input.reg.length > 0) {
            // const reg1 = new RegExp(this.data_measured_input.reg[0])
            // const reg2 = new RegExp(this.data_measured_input.reg[1])
            // const reg3 = new RegExp(this.data_measured_input.reg[2])
            // const reg = new RegExp(this.data_measured_input.reg[this.data_measured_input.regType])()
            var _iterator = _createForOfIteratorHelper(this.data_measured_input.reg),
              _step;

            try {
              for (_iterator.s(); !(_step = _iterator.n()).done;) {
                var aReg = _step.value;
                var reg1 = new RegExp(aReg);

                if (!reg1.test(newVal) && newVal !== '') {
                  console.warn('校验失败', newVal, oldVal);
                  this.value = oldVal;
                  return;
                }
              }
            } catch (err) {
              _iterator.e(err);
            } finally {
              _iterator.f();
            }
          } // reg是字符串的情况


          if (this.data_measured_input.reg && typeof this.data_measured_input.reg == 'string' && this.data_measured_input.reg.length > 0) {
            var _reg = new RegExp(this.data_measured_input.reg);

            if (!_reg.test(newVal) && newVal !== '') {
              console.warn('校验失败', newVal);
              this.value = oldVal;
              return;
            }
          }
        } // 自动转换的情况


        if (this.data_measured_input.regType && this.data_measured_input.regType != 0) {
          // console.log('自动转换')
          // result = this.dealInputValue(newVal, this.data_measured_input.regType)
          console.log('自动转换');

          var _reg2 = new RegExp('^[0-9A-Z]+$');

          var reg2 = new RegExp('^[0-9a-z ]+$');
          var reg3 = new RegExp('^[0-9A-Za-z.]+$');
          var reg4 = new RegExp('^[0-9-]+$'); // 只允许数字和-（中杠）

          var reg5 = new RegExp('^[0-9]+$'); // 只允许数字 ）

          var reg6 = new RegExp('^[0-9.]+$'); // 只允许数字和小数点

          switch (this.data_measured_input.regType) {
            case 0:
              break;

            case 1:
              console.log('情况1');
              result = htmlNewVal.toUpperCase();

              if (!_reg2.test(result) && result.length > 0) {
                console.warn('校验失败', result);
                this.value = oldVal;
                return;
              }

              break;

            case 2:
              console.log('情况2');
              result = htmlNewVal.toLowerCase();

              if (!reg2.test(result) && result.length > 0) {
                console.warn('校验失败', result);
                this.value = oldVal;
                return;
              }

              break;

            case 3:
              console.log('情况3');
              result = htmlNewVal;

              if (!reg3.test(result) && result.length > 0) {
                console.warn('校验失败', result);
                this.value = oldVal;
                return;
              }

              break;

            case 4:
              console.log('情况4');
              result = htmlNewVal;

              if (!reg4.test(result) && result.length > 0) {
                console.warn('校验失败', result);
                this.value = oldVal;
                return;
              }

              break;

            case 5:
              console.log('情况5');

              if (!reg5.test(newVal) && newVal.length > 0) {
                console.warn('校验失败', newVal);
                this.selValue = oldVal;
                return;
              }

              break;

            case 6:
              console.log('情况6');

              if (!reg6.test(newVal) && newVal.length > 0) {
                console.warn('校验失败', newVal);
                this.selValue = oldVal;
                return;
              }

              break;
          }
        } // 处理完了result值


        console.log('返回值', result);
        this.value = result;
        var obj = {
          id: this.data_measured_input.id,
          value: result
        }; // 有tableId的情况

        if (this.tableId) {
          // 其他
          obj.tableId = this.tableId;
          obj.type = 2;
          var json = JSON.stringify(obj); // localStorage.tableSelectVal = ''
          // localStorage.tableSelectVal = json

          if (this.ispc) {
            try {
              if (window.chrome.webview) {
                window.chrome.webview.postMessage(obj);
              }
            } catch (e) {
              console.log(e);
            }
          } else {
            window.AutelJniCall.SetParam('tableVal', json);
          }
        } else {
          // 没有tableId的情况
          // if (this.data_measured_input.reg) {
          //   const reg = new RegExp(this.data_measured_input.reg)
          //   if (!reg.test(newVal)) {
          //     console.warn('校验失败', newVal, oldVal)
          //     this.value = oldVal
          //     return
          //   }
          // }
          if (navigator.appVersion.includes('Windows')) {
            // console.log(newVal, oldVal, obj)
            try {
              var json3 = {
                message: 32,
                args: {
                  id: this.data_measured_input.id,
                  val: result
                }
              };

              if (window.chrome.webview) {
                window.chrome.webview.postMessage(json3);
              }
            } catch (e) {
              console.log(e);
            }
          } else {
            window.AutelJniCall.SetParam('notifyMeasuredVal', JSON.stringify(obj));
          }
        }
      },
      immediate: true
    }
  },
  template: "\n      <div tem-measured-input class=\"temMeasuredInputBox\">\n        <div \n          v-show=\"data_measured_input.leftText\" \n          class=\"leftText\" \n          :style=\"{\n            'font-size': parseInt(base_body) + 2 + 'px'\n          }\"\n          v-html=\"data_measured_input.leftText\"\n        ></div>\n        <div \n          class=\"measuredInputBox\" \n          :style=\"tableId ? { width: '100%'} : {}\"\n        >\n          <textarea\n            autocomplete=\"off\" \n            class=\"measuredInput\"\n            v-show=\"!data_measured_input.hideInput\" \n            v-model=\"value\" \n            style=\"vertical-align: middle;\"\n            :placeholder=\"data_measured_input.placeholder\" \n            :id=\"data_measured_input.id\" \n            :type=\"data_measured_input.type\" \n            :style=\"{\n              width: tableId ? '100%' : data_measured_input.width + 'px',\n              minWidth: tableId ? '0px' :'220px',\n              'padding-right': data_measured_input.unit ? data_measured_input.unit.length * 10 + 10 + 'px' : ''\n            }\"\n            @input=\"getTextHeight($event)\"\n            @blur=\"notifyMeasuredVal\"\n          ></textarea>\n          <div v-show=\"data_measured_input.unit\" class=\"unitDiv\" :style=\"{'font-size': parseInt(base_body) + 1 + 'px'}\">{{data_measured_input.unit}}</div>\n        </div>\n        <div \n          v-show=\"data_measured_input.btnImg || data_measured_input.btnText\" \n          class=\"greyButton\" \n          :class=\"{disabled: data_measured_input.btnStatus === 'disenable'}\"\n          @click=\"getMeasured(data_measured_input.id)\"\n        >\n          <img \n            v-if=\"data_measured_input.btnStatus === 'disenable' && data_measured_input.disabledBtnImg\" \n            :src=\"data_measured_input.disabledBtnImg\" \n            alt=\"\">\n          <img \n            v-else-if=\"data_measured_input.btnStatus !== 'disenable' && data_measured_input.btnImg\" \n            :src=\"data_measured_input.btnImg\" \n            alt=\"\">\n          <div v-else>{{data_measured_input.btnText}}</div>\n        </div>\n      </div>\n    "
});
/**下拉框 */

Vue.component('temDropDown', {
  props: ['data_drop_down', 'ispc', 'tableId'],
  data: function data() {
    return {
      isDropDown: false,
      width: 180,
      height: 38,
      base_body: localStorage.base_body,
      selValue: ''
    };
  },
  created: function created() {
    this.data_drop_down.width && (this.width = this.data_drop_down.width);
    this.data_drop_down.height && (this.height = this.data_drop_down.height);
    this.data_drop_down.selValue && (this.selValue = this.data_drop_down.selValue);
  },
  mounted: function mounted() {
    // console.log('temDropDown')
    // console.log(this.data_drop_down)
    this.listenerScroll();
  },
  watch: {
    // data_drop_down: {
    //   immediate: true,
    //   deep: true,
    //   handler: function (newVal) {
    //     console.log('值更新')
    //     console.log(newVal)
    //     console.log(this.data_drop_down)
    //   }
    // },
    selValue: function selValue(newVal, oldVal) {
      if (newVal == oldVal) {
        return;
      } // console.log(newVal)
      // console.log(oldVal)
      // 动态修改
      //  this.data_drop_down.selValue = this.data_drop_down.selValue + ''
      // 最大长度


      if (this.data_drop_down.hasOwnProperty('maxLength') && typeof this.data_drop_down.maxLength == 'number') {
        var maxLength = this.data_drop_down.maxLength;

        if (newVal.length > maxLength) {
          console.warn('超过最大长度');
          this.selValue = oldVal;
          return;
        }
      } // 校验和自动转换


      if (!this.data_drop_down.regType || this.data_drop_down.regType == 0) {
        console.log('不用自动转换的情况'); // reg是数组的情况

        if (this.data_drop_down.reg && this.data_drop_down.reg instanceof Array && this.data_drop_down.reg.length > 0) {
          // const reg1 = new RegExp(this.data_drop_down.reg[0])
          // const reg2 = new RegExp(this.data_drop_down.reg[1])
          // const reg3 = new RegExp(this.data_drop_down.reg[2])
          // if (!reg1.test(newVal) && !reg2.test(newVal) && !reg3.test(newVal) && newVal !== '') {
          //   console.warn('校验失败', newVal)
          //   this.selValue = oldVal
          //   return
          // }
          var _iterator2 = _createForOfIteratorHelper(this.data_drop_down.reg),
            _step2;

          try {
            for (_iterator2.s(); !(_step2 = _iterator2.n()).done;) {
              var aReg = _step2.value;
              var reg1 = new RegExp(aReg);

              if (!reg1.test(newVal) && newVal !== '') {
                console.warn('校验失败', newVal, oldVal);
                this.selValue = oldVal;
                return;
              }
            }
          } catch (err) {
            _iterator2.e(err);
          } finally {
            _iterator2.f();
          }
        } // reg是字符串的情况


        if (this.data_drop_down.reg && typeof this.data_drop_down.reg == 'string' && this.data_drop_down.reg.length > 0) {
          var _reg3 = new RegExp(this.data_drop_down.reg);

          if (!_reg3.test(newVal) && newVal !== '') {
            console.warn('校验失败', newVal);
            this.selValue = oldVal;
            return;
          }
        }
      }

      if (this.data_drop_down.regType && this.data_drop_down.regType != 0) {
        console.log('自动转换的情况'); // this.data_drop_down.selValue = this.dealInputValue(newVal, this.data_drop_down.regType)

        var _reg4 = new RegExp('^[0-9A-Z]+$');

        var reg2 = new RegExp('^[0-9a-z ]+$');
        var reg3 = new RegExp('^[0-9A-Za-z.]+$');
        var reg4 = new RegExp('^[0-9-]+$'); // 只允许数字和-（中杠）

        var reg5 = new RegExp('^[0-9]+$'); // 只允许数字 ）

        var reg6 = new RegExp('^[0-9.]+$'); // 只允许数字和小数点

        switch (this.data_drop_down.regType) {
          case 0:
            break;

          case 1:
            console.log('情况1');
            newVal = newVal.toUpperCase();

            if (!_reg4.test(newVal) && newVal.length > 0) {
              console.warn('校验失败', newVal);
              this.selValue = oldVal;
              return;
            }

            break;

          case 2:
            console.log('情况2');
            newVal = newVal.toLowerCase();

            if (!reg2.test(newVal) && newVal.length > 0) {
              console.warn('校验失败', newVal);
              this.selValue = oldVal;
              return;
            }

            break;

          case 3:
            console.log('情况3');

            if (!reg3.test(newVal) && newVal.length > 0) {
              console.warn('校验失败', newVal);
              this.selValue = oldVal;
              return;
            }

            break;

          case 4:
            console.log('情况4');

            if (!reg4.test(newVal) && newVal.length > 0) {
              console.warn('校验失败', newVal);
              this.selValue = oldVal;
              return;
            }

            break;

          case 5:
            console.log('情况5');

            if (!reg5.test(newVal) && newVal.length > 0) {
              console.warn('校验失败', newVal);
              this.selValue = oldVal;
              return;
            }

            break;

          case 6:
            console.log('情况6');

            if (!reg6.test(newVal) && newVal.length > 0) {
              console.warn('校验失败', newVal);
              this.selValue = oldVal;
              return;
            }

            break;
        }
      } // 最后赋值


      console.log('完成处理后的值', newVal);
      this.selValue = newVal;
      this.data_drop_down.selValue = newVal;
    }
  },
  methods: {
    // 开关下拉框
    toggleSelect: function toggleSelect() {
      var _this8 = this;

      this.isDropDown = !this.isDropDown;

      if (this.isDropDown) {
        this.$nextTick(function () {
          _this8.setListPosition();
        });
      }
    },

    /**
     * PC端监听滚动
     */
    listenerScroll: function listenerScroll() {
      var _this9 = this;

      var container = document.getElementById('container');
      container.addEventListener('scroll', function () {
        _this9.isDropDown = false;
      });
    },

    /**
     * 设置下拉列表的位置
     */
    setListPosition: function setListPosition() {
      var dropDownDom = document.getElementById(this.data_drop_down.id);
      var selectBoxDom = dropDownDom.getElementsByClassName('selectBox')[0];
      var optionsBoxDom = dropDownDom.getElementsByClassName('optionsBox')[0];
      var top = selectBoxDom.getBoundingClientRect().top;
      var bottom = selectBoxDom.getBoundingClientRect().bottom;
      var left = selectBoxDom.getBoundingClientRect().left;
      var width = selectBoxDom.getBoundingClientRect().width;
      var height = optionsBoxDom.getBoundingClientRect().height;
      var clientHeight = document.documentElement.clientHeight;
      optionsBoxDom.style.left = left + 'px';
      optionsBoxDom.style.width = width + 'px';
      optionsBoxDom.style['word-break'] = 'break-all'; // optionsBoxDom.style['text-align'] = 'left'

      if (clientHeight - bottom - 10 > height) {
        optionsBoxDom.style.top = bottom + 10 + 'px';
      } else {
        optionsBoxDom.style.top = top - height - 10 + 'px';
      }
    },
    // 选中内容
    selectChange: function selectChange(item) {
      this.data_drop_down.selIndex = item.index;
      this.selValue = item.value;
      this.data_drop_down.selValue = item.value;
      this.isDropDown = false;
      this.notifySelectVal();
    },
    // 关闭下拉列表
    closeSelect: function closeSelect() {
      this.isDropDown = false;
    },

    /**
     * 获取下拉框值
     * * @param {*} id
     */
    getSelectVal: function getSelectVal(id) {
      if (this.data_drop_down.btnStatus === 'disenable') {
        return;
      }

      this.$root.getSelectVal(id);
    },
    // 通知下拉框选中值
    notifySelectVal: function notifySelectVal(e) {
      var _this10 = this;

      if (e) {
        var flag = true;
        this.data_drop_down.list.map(function (item) {
          if (item.value === _this10.data_drop_down.selValue) {
            flag = false;
          }
        });

        if (flag) {
          this.data_drop_down.selIndex = -1;
        }
      }

      var obj = {
        id: this.data_drop_down.id,
        selIndex: this.data_drop_down.selIndex,
        selValue: this.data_drop_down.selValue
      };
      console.log(this.ispc);

      if (this.tableId) {
        obj.tableId = this.tableId;
        obj.type = 1;
        var json = JSON.stringify(obj); // localStorage.tableSelectVal = ''
        // localStorage.tableSelectVal = json

        if (this.ispc) {
          try {
            if (window.chrome.webview) {
              window.chrome.webview.postMessage(obj);
            }
          } catch (e) {
            console.log(e);
          }
        } else {
          window.AutelJniCall.SetParam('tableVal', json);
        }
      } else {
        if (this.ispc) {
          try {
            var json3 = {
              message: 33,
              args: {
                id: obj.id,
                selIndex: obj.selIndex,
                selValue: obj.selValue
              }
            };

            if (window.chrome.webview) {
              window.chrome.webview.postMessage(json3);
            }
          } catch (e) {
            console.log(e);
          }
        } else {
          window.AutelJniCall.SetParam('notifySelectVal', JSON.stringify(obj));
        }
      }
    } // // 输入内容
    // handleKeyup(e) {
    //   this.selValue = e.target.value
    //   // e.target.value = ''
    //   // console.log(this.data_drop_down)
    //   // // 动态修改
    //   // this.data_drop_down.selValue = this.data_drop_down.selValue + ''
    //   // // 最大长度
    //   // if (this.data_drop_down.hasOwnProperty('maxLength') && typeof this.data_drop_down.maxLength == 'number') {
    //   //   let maxLength = this.data_drop_down.maxLength
    //   //   if (this.data_drop_down.selValue.length > maxLength) {
    //   //     console.log('超过最大长度')
    //   //     this.data_drop_down.selValue = this.data_drop_down.selValue.substring(0, maxLength)
    //   //     e.target.value = this.data_drop_down.selValue
    //   //     return
    //   //   }
    //   // }
    //   // if (!this.data_drop_down.regType || this.data_drop_down.regType == 0) {
    //   //   console.log('不用自动转换的情况')
    //   //   if (this.data_drop_down.reg && this.data_drop_down.reg.length > 0) {
    //   //     let newVal = this.data_drop_down.selValue
    //   //     const reg1 = new RegExp(this.data_drop_down.reg[0])
    //   //     const reg2 = new RegExp(this.data_drop_down.reg[1])
    //   //     const reg3 = new RegExp(this.data_drop_down.reg[2])
    //   //     if (!reg1.test(newVal) && !reg2.test(newVal) && !reg3.test(newVal) && newVal !== '') {
    //   //       console.warn('校验失败', newVal)
    //   //       this.data_drop_down.selValue = newVal.slice(0, -1)
    //   //       e.target.value = this.data_drop_down.selValue
    //   //       console.log(this.data_drop_down.selValue)
    //   //       return
    //   //     }
    //   //   }
    //   // } else {
    //   //   console.log('自动转换的情况')
    //   //   this.data_drop_down.selValue = this.dealInputValue(this.data_drop_down.selValue, this.data_drop_down.regType)
    //   // }
    //   // e.target.value = this.data_drop_down.selValue
    // },

    /**
     * 输入框值的转换
     */
    // dealInputValue(oldVal, regType) {
    //   let newVal = ''
    //   const reg1 = new RegExp('^[0-9A-Z.]+$')
    //   const reg2 = new RegExp('^[0-9a-z ]+$')
    //   const reg3 = new RegExp('^[0-9A-Za-z.]+$')
    //   switch (regType) {
    //     case 0:
    //       newVal = oldVal
    //       break
    //     case 1:
    //       console.log('情况1')
    //       newVal = oldVal.toUpperCase()
    //       if (!reg1.test(newVal) && newVal.length > 0) {
    //         console.warn('校验失败', newVal)
    //         newVal = newVal.slice(0, -1)
    //       }
    //       break
    //     case 2:
    //       console.log('情况2')
    //       newVal = oldVal.toLowerCase()
    //       if (!reg2.test(newVal) && newVal.length > 0) {
    //         console.warn('校验失败', newVal)
    //         newVal = newVal.slice(0, -1)
    //       }
    //       break
    //     case 3:
    //       console.log('情况3')
    //       newVal = oldVal
    //       if (!reg3.test(newVal) && newVal.length > 0) {
    //         console.warn('校验失败', newVal)
    //         newVal = newVal.slice(0, -1)
    //       }
    //       break
    //   }
    //   return newVal
    // }

  },
  template: "\n      <div tem-drop-down class=\"dropDownBox\" :style=\"{'font-size': parseInt(base_body) + 1 + 'px'}\" :id=\"data_drop_down.id\">\n        <div v-show=\"data_drop_down.leftText\" class=\"leftText\" :style=\"{'font-size': parseInt(base_body) + 2 + 'px'}\" v-html=\"data_drop_down.leftText\"></div>\n        <div v-outside=\"closeSelect\" class=\"selectBox\" :style=\"tableId ? { width: '100%', height: height + 'px'} : { width: width + 'px', height: height + 'px'}\">\n          <div v-if=\"data_drop_down.type === 'input'\" class=\"inputBox\">\n            <input \n              class=\"selectButton inputAllStyle\"\n              v-model=\"data_drop_down.selValue\" \n              :placeholder=\"data_drop_down.placeholder\" \n              @focus=\"closeSelect\" \n              @blur=\"notifySelectVal\"\n            >\n            <span class=\"arrowBox hasBorder\" :class=\"{ isDropUp: isDropDown }\" \n              :style=\"{ width: height + 'px', height: height - 1 + 'px' }\" @click.prevent=\"toggleSelect\">\n            </span>\n          </div>\n          <button v-else class=\"selectButton inputAllStyle\" @click.prevent=\"toggleSelect\">\n            <span v-show=\"data_drop_down.placeholder && !data_drop_down.selValue\" \n              class=\"placeholder\" :style=\"{'font-size': base_body + 'px'}\" v-html=\"data_drop_down.placeholder\"></span>\n            <span class=\"selectVal \" v-html=\"data_drop_down.selValue\"></span>\n            <span class=\"arrowBox hasBorder\" :class=\"{ isDropUp: isDropDown }\" \n              :style=\"{ width: height + 'px', height: height - 1 + 'px' }\">\n            </span>\n          </button>\n          <div v-show=\"isDropDown\" class=\"optionsBox\" :style=\"{ top: height + 4 + 'px'}\">\n            <ul class=\"optionUl\">\n              <li v-for=\"(item, index) in data_drop_down.list\" :key=\"index\" \n                class=\"optionLi vux-1px-b\"\n                :class=\"{ active: data_drop_down.selValue === item.value }\" \n                :style=\"{'min-height': height + 'px', 'text-align': 'left'}\"  \n                @click=\"selectChange(item);\"\n                v-html=\"item.value\"\n              >\n              </li>\n              <li v-if=\"!data_drop_down.list.length\" class=\"noData\" \n                :style=\"{ height: height + 'px', 'line-height': height + 'px' }\"\n              >No Data</li>\n            </ul>\n          </div>\n        </div>\n        <div \n          v-show=\"data_drop_down.btnImg || data_drop_down.btnText\" \n          class=\"greyButton\" \n          :class=\"{disabled: data_drop_down.btnStatus === 'disenable'}\"\n          @click=\"getSelectVal(data_drop_down.id)\"\n        >\n          <img \n            v-if=\"data_drop_down.btnStatus === 'disenable' && data_drop_down.disabledBtnImg\" \n            :src=\"data_drop_down.disabledBtnImg\" \n            alt=\"\">\n          <img \n            v-else-if=\"data_drop_down.btnStatus !== 'disenable' && data_drop_down.btnImg\" \n            :src=\"data_drop_down.btnImg\" \n            alt=\"\">\n          <div v-else>{{data_drop_down.btnText}}</div>\n        </div>\n      </div>\n    "
});
/**动态showDiv */

Vue.component('temShowDiv', {
  props: ['data_show_div', 'echart_text_index', 'ispc', 'globalization'],
  template: "\n      <div tem-show-div class=\"updateDivBox\">\n        <div class=\"showDiv hidden\" :class=\"{'show': item[0] && item[0].viewShow}\" v-for=\"(item, index) in data_show_div\" :key=\"index\">\n          <template v-for=\"(node, i) in item\">\n            <tem-img            :style=\"node.style\" v-if=\"node.name === 'temImg'\"           :data_img=\"node.data\" \n              :globalization=\"globalization\" />\n            <tem-img-list       :style=\"node.style\" v-if=\"node.name === 'temImgList'\"       :data_img=\"node.data\" \n              :globalization=\"globalization\" />\n            <tem-h1             :style=\"node.style\" v-if=\"node.name === 'temH1'\"            :data_h1=\"node.data\" />\n            <tem-warning        :style=\"node.style\" v-if=\"node.name === 'temWarning'\"       :data_warning=\"node.data\" />\n            <tem-notices        :style=\"node.style\" v-if=\"node.name === 'temNotices'\"       :data_notices=\"node.data\" />\n            <tem-btn-tips       :style=\"node.style\" v-if=\"node.name === 'temBtnTips'\"       :data_btn_tips=\"node.data\" />\n            <tem-progress-bar   :style=\"node.style\" v-if=\"node.name === 'temProgressBar'\"   :data_progress_bar=\"node.data\" />\n            <tem-dtc-select     :style=\"node.style\" v-if=\"node.name === 'temDtcSelect'\"     :data_dtc_select=\"node.data\" />\n            <tem-ul             :style=\"node.style\" v-if=\"node.name === 'temUl'\"            :data_ul=\"node.data\" />\n            <tem-table          :style=\"node.style\" v-if=\"node.name === 'temTable'\"         :data_table=\"node.data\" \n              :echart_text_index=\"echart_text_index\" :ispc=\"ispc\" />\n            <tem-measured-input :style=\"node.style\" v-if=\"node.name === 'temMeasuredInput'\" :data_measured_input=\"node.data\" \n              :ispc=\"ispc\" />\n            <tem-drop-down      :style=\"node.style\" v-if=\"node.name === 'temDropDown'\"      :data_drop_down=\"node.data\" :ispc=\"ispc\" />\n          </template>\n        </div>\n      </div>\n    "
});